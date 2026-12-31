package com.axonix.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject

data class GameEntry(
    val packageName: String,
    val name: String,
)

data class RecentEntry(
    val packageName: String,
    val lastUsedAt: Long,
)

data class LibraryState(
    val games: List<GameEntry> = emptyList(),
    val selectedPackage: String? = null,
    val recent: List<RecentEntry> = emptyList(),
    val sessionActive: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val shizukuIntroDecisionMade: Boolean = false,
    val shizukuIntroPending: Boolean = false,
)

/**
 * Lightweight local store for the game library, the selected game and recent games.
 * Data is kept in SharedPreferences as JSON so it survives app restarts and updates.
 */
class AxonixRepository private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(LibraryState())
    val state: StateFlow<LibraryState> = _state.asStateFlow()

    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val persistMutex = Mutex()

    @Volatile
    private var loaded = false

    // Load persisted data immediately so the first UI frame shows the real state.
    init {
        load()
    }

    @Synchronized
    fun load() {
        if (loaded) return
        val games = readGames()
        val selected = prefs.getString(KEY_SELECTED, null)
            ?.takeIf { pkg -> games.any { it.packageName == pkg } }
            ?: games.firstOrNull()?.packageName
        val recent = readRecent()
            .filter { entry -> games.any { it.packageName == entry.packageName } }
            .sortedByDescending { it.lastUsedAt }
        val onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING, false)
        var shizukuIntroDecisionMade = prefs.getBoolean(KEY_SHIZUKU_INTRO_DECISION, false)
        val shizukuIntroPending = prefs.getBoolean(KEY_SHIZUKU_INTRO_PENDING, false)
        // Existing installs already completed onboarding before this feature existed; do not
        // interrupt them with the first-launch popup.
        if (onboardingCompleted && !shizukuIntroDecisionMade && !shizukuIntroPending) {
            shizukuIntroDecisionMade = true
            try {
                prefs.edit().putBoolean(KEY_SHIZUKU_INTRO_DECISION, true).commit()
            } catch (_: Throwable) {
            }
        }
        _state.value = LibraryState(
            games = games,
            selectedPackage = selected,
            recent = recent,
            sessionActive = false,
            onboardingCompleted = onboardingCompleted,
            shizukuIntroDecisionMade = shizukuIntroDecisionMade,
            shizukuIntroPending = shizukuIntroPending,
        )
        loaded = true
    }

    fun addGames(entries: List<GameEntry>) {
        if (entries.isEmpty()) return
        load()
        _state.update { current ->
            val known = current.games.mapTo(HashSet()) { it.packageName }
            val newGames = entries
                .filter { it.packageName.isNotBlank() && known.add(it.packageName) }
                .map { it.copy(name = it.name.ifBlank { it.packageName }) }
            if (newGames.isEmpty()) {
                current
            } else {
                current.copy(
                    games = current.games + newGames,
                    selectedPackage = current.selectedPackage ?: newGames.first().packageName,
                )
            }
        }
        persist()
    }

    fun removeGames(packageNames: Set<String>) {
        if (packageNames.isEmpty()) return
        load()
        _state.update { current ->
            val removed = current.games.filter { it.packageName in packageNames }.map { it.packageName }.toSet()
            if (removed.isEmpty()) return@update current
            val oldIndex = current.games.indexOfFirst { it.packageName == current.selectedPackage }
            val remaining = current.games.filterNot { it.packageName in removed }
            val selected = when {
                current.selectedPackage != null && current.selectedPackage !in removed -> current.selectedPackage
                remaining.isEmpty() -> null
                else -> remaining[oldIndex.coerceIn(0, remaining.lastIndex)].packageName
            }
            current.copy(
                games = remaining,
                selectedPackage = selected,
                recent = current.recent.filterNot { it.packageName in removed },
            )
        }
        persist()
    }

    fun selectGame(packageName: String) {
        load()
        val before = _state.value
        if (before.games.none { it.packageName == packageName }) return
        if (before.selectedPackage == packageName) return
        _state.update { it.copy(selectedPackage = packageName) }
        persist()
    }

    fun recordRecent(packageName: String, timestamp: Long = System.currentTimeMillis()) {
        load()
        var changed = false
        _state.update { current ->
            if (current.games.none { it.packageName == packageName }) {
                return@update current
            }
            val updated = buildList {
                add(RecentEntry(packageName, timestamp))
                current.recent.forEach { entry ->
                    if (entry.packageName != packageName && size < MAX_RECENT) add(entry)
                }
            }.sortedByDescending { it.lastUsedAt }
            changed = true
            current.copy(recent = updated)
        }
        if (changed) persist()
    }

    fun clearRecent() {
        load()
        if (_state.value.recent.isEmpty()) return
        _state.update { it.copy(recent = emptyList()) }
        persist()
    }

    fun completeOnboarding() {
        load()
        if (_state.value.onboardingCompleted) return
        _state.update { it.copy(onboardingCompleted = true) }
        // Write immediately so the first-launch flag survives an instant app kill.
        // The dedicated key is not touched by persist(), so no async write can overwrite it.
        try {
            prefs.edit().putBoolean(KEY_ONBOARDING, true).commit()
        } catch (_: Throwable) {
            // A persistence failure must never crash the app.
        }
    }

    fun setSessionActive(active: Boolean) {
        _state.update { it.copy(sessionActive = active) }
    }

    fun setShizukuIntroDecisionMade(value: Boolean) {
        load()
        try {
            prefs.edit().putBoolean(KEY_SHIZUKU_INTRO_DECISION, value).commit()
        } catch (_: Throwable) {
        }
        _state.update { it.copy(shizukuIntroDecisionMade = value) }
        if (value) setShizukuIntroPending(false)
    }

    fun setShizukuIntroPending(value: Boolean) {
        load()
        try {
            prefs.edit().putBoolean(KEY_SHIZUKU_INTRO_PENDING, value).commit()
        } catch (_: Throwable) {
        }
        _state.update { it.copy(shizukuIntroPending = value) }
    }

    /** Replaces stored game labels with fresh PackageManager labels, keyed by package. */
    fun updateGameNames(names: Map<String, String>) {
        if (names.isEmpty()) return
        load()
        var changed = false
        _state.update { current ->
            val updated = current.games.map { game ->
                val fresh = names[game.packageName]
                if (fresh != null && fresh.isNotBlank() && fresh != game.name) {
                    changed = true
                    game.copy(name = fresh)
                } else {
                    game
                }
            }
            if (changed) current.copy(games = updated) else current
        }
        if (changed) persist()
    }

    private fun persist() {
        persistScope.launch {
            persistMutex.withLock {
                val snapshot = _state.value
                try {
                    val editor = prefs.edit()
                    editor.putString(KEY_GAMES, gamesToJson(snapshot.games))
                    editor.putString(KEY_RECENT, recentToJson(snapshot.recent))
                    if (snapshot.selectedPackage != null) {
                        editor.putString(KEY_SELECTED, snapshot.selectedPackage)
                    } else {
                        editor.remove(KEY_SELECTED)
                    }
                    editor.commit()
                } catch (_: Throwable) {
                    // A persistence failure must never crash the app.
                }
            }
        }
    }

    private fun readGames(): List<GameEntry> {
        val raw = prefs.getString(KEY_GAMES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val result = ArrayList<GameEntry>(array.length())
            val seen = HashSet<String>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val pkg = obj.optString(KEY_PACKAGE)
                if (pkg.isBlank() || !seen.add(pkg)) continue
                val name = obj.optString(KEY_NAME).ifBlank { pkg }
                result.add(GameEntry(pkg, name))
            }
            result
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun readRecent(): List<RecentEntry> {
        val raw = prefs.getString(KEY_RECENT, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val result = ArrayList<RecentEntry>(array.length())
            val seen = HashSet<String>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val pkg = obj.optString(KEY_PACKAGE)
                val time = obj.optLong(KEY_LAST_USED, 0L)
                if (pkg.isBlank() || time <= 0L || !seen.add(pkg)) continue
                result.add(RecentEntry(pkg, time))
            }
            result
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun gamesToJson(games: List<GameEntry>): String {
        val array = JSONArray()
        games.forEach { game ->
            array.put(JSONObject().put(KEY_PACKAGE, game.packageName).put(KEY_NAME, game.name))
        }
        return array.toString()
    }

    private fun recentToJson(recent: List<RecentEntry>): String {
        val array = JSONArray()
        recent.forEach { entry ->
            array.put(JSONObject().put(KEY_PACKAGE, entry.packageName).put(KEY_LAST_USED, entry.lastUsedAt))
        }
        return array.toString()
    }

    companion object {
        private const val PREFS_NAME = "axonix_library"
        private const val KEY_GAMES = "games_v1"
        private const val KEY_RECENT = "recent_v1"
        private const val KEY_SELECTED = "selected_package_v1"
        private const val KEY_ONBOARDING = "onboarding_completed_v1"
        private const val KEY_SHIZUKU_INTRO_DECISION = "shizuku_intro_decision_made"
        private const val KEY_SHIZUKU_INTRO_PENDING = "shizuku_intro_pending_v1"
        private const val KEY_PACKAGE = "packageName"
        private const val KEY_NAME = "name"
        private const val KEY_LAST_USED = "lastUsedAt"
        private const val MAX_RECENT = 20

        @Volatile
        private var instance: AxonixRepository? = null

        fun getInstance(context: Context): AxonixRepository {
            return instance ?: synchronized(this) {
                instance ?: AxonixRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
