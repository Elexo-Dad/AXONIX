package com.axonix.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.axonix.app.core.InstalledApp
import com.axonix.app.core.PackageManagerHelper
import com.axonix.app.core.ShizukuConnectionState
import com.axonix.app.core.ShizukuManager
import com.axonix.app.core.SystemPermissions
import com.axonix.app.data.AxonixRepository
import com.axonix.app.data.GameEntry
import com.axonix.app.data.RecentEntry
import com.axonix.app.service.GameBoosterOverlayService
import com.axonix.app.service.GamingSessionService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AxonixUiState(
    val games: List<GameEntry> = emptyList(),
    val selectedPackage: String? = null,
    val recent: List<RecentEntry> = emptyList(),
    val sessionActive: Boolean = false,
    val searchQuery: String = "",
    val installedApps: List<InstalledApp> = emptyList(),
    val installedAppsLoading: Boolean = false,
    val overlayGranted: Boolean = false,
    val usageAccessGranted: Boolean = false,
    val notificationGranted: Boolean = false,
    val writeSettingsGranted: Boolean = false,
    val shizukuConnected: Boolean = false,
    val shizukuState: ShizukuConnectionState = ShizukuConnectionState.NOT_RUNNING,
    val shizukuIntroDecisionMade: Boolean = false,
    val shizukuIntroPending: Boolean = false,
    val onboardingCompleted: Boolean = false,
) {
    val selectedGame: GameEntry?
        get() = games.firstOrNull { it.packageName == selectedPackage }
}

class AxonixViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = AxonixRepository.getInstance(appContext)

    init {
        ShizukuManager.init(appContext)
    }

    private data class LocalState(
        val searchQuery: String = "",
        val installedApps: List<InstalledApp> = emptyList(),
        val installedAppsLoading: Boolean = false,
        val overlayGranted: Boolean = false,
        val usageAccessGranted: Boolean = false,
        val notificationGranted: Boolean = false,
        val writeSettingsGranted: Boolean = false,
    )

    private data class LocalPermissions(
        val overlay: Boolean,
        val usage: Boolean,
        val notifications: Boolean,
        val writeSettings: Boolean,
        val shizuku: Boolean,
    )

    private data class LaunchOutcome(
        val launchError: String? = null,
        val sessionStartFailed: Boolean = false,
    )

    private val local = MutableStateFlow(LocalState())

    // The repository is loaded synchronously, so the first frame already has the real
    // onboarding state. This prevents the Permission Setup screen from flashing on launch.
    private val initialUiState = AxonixUiState(
        games = repository.state.value.games,
        selectedPackage = repository.state.value.selectedPackage,
        recent = repository.state.value.recent,
        onboardingCompleted = repository.state.value.onboardingCompleted,
        shizukuState = ShizukuManager.state.value,
        shizukuConnected = ShizukuManager.state.value == ShizukuConnectionState.CONNECTED,
        shizukuIntroDecisionMade = repository.state.value.shizukuIntroDecisionMade,
        shizukuIntroPending = repository.state.value.shizukuIntroPending,
    )

    val uiState: StateFlow<AxonixUiState> = combine(
        repository.state,
        local,
        ShizukuManager.state,
    ) { repo, state, shizukuState ->
        AxonixUiState(
            games = repo.games,
            selectedPackage = repo.selectedPackage,
            recent = repo.recent,
            sessionActive = repo.sessionActive,
            searchQuery = state.searchQuery,
            installedApps = state.installedApps,
            installedAppsLoading = state.installedAppsLoading,
            overlayGranted = state.overlayGranted,
            usageAccessGranted = state.usageAccessGranted,
            notificationGranted = state.notificationGranted,
            writeSettingsGranted = state.writeSettingsGranted,
            shizukuConnected = shizukuState == ShizukuConnectionState.CONNECTED,
            shizukuState = shizukuState,
            shizukuIntroDecisionMade = repo.shizukuIntroDecisionMade,
            shizukuIntroPending = repo.shizukuIntroPending,
            onboardingCompleted = repo.onboardingCompleted,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialUiState)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            val removed = withContext(Dispatchers.IO) {
                repository.load()
                val missing = pruneMissingGames()
                refreshStoredLabels()
                missing
            }
            applyPermissions(readPermissions())
            if (removed.isNotEmpty()) {
                emitMessage("Removed ${removed.size} unavailable app(s) from your library.")
            }
        }
    }

    fun onAppResumed() {
        GameBoosterOverlayService.stop(appContext)
        viewModelScope.launch {
            ShizukuManager.refresh()
            applyPermissions(readPermissions())
        }
    }

    fun refreshSystemState() {
        viewModelScope.launch {
            ShizukuManager.refresh()
            applyPermissions(readPermissions())
        }
    }

    private suspend fun readPermissions(): LocalPermissions = withContext(Dispatchers.IO) {
        LocalPermissions(
            overlay = SystemPermissions.hasOverlayPermission(appContext),
            usage = SystemPermissions.hasUsageAccess(appContext),
            notifications = SystemPermissions.hasNotificationPermission(appContext),
            writeSettings = SystemPermissions.hasWriteSettingsPermission(appContext),
            shizuku = ShizukuManager.state.value == ShizukuConnectionState.CONNECTED,
        )
    }

    private fun applyPermissions(permissions: LocalPermissions) {
        local.update {
            it.copy(
                overlayGranted = permissions.overlay,
                usageAccessGranted = permissions.usage,
                notificationGranted = permissions.notifications,
                writeSettingsGranted = permissions.writeSettings,
            )
        }
    }

    /**
     * Re-reads every library game's label from PackageManager so a stored label can never
     * show the name of a different app. Must run on an IO dispatcher.
     */
    private fun refreshStoredLabels() {
        val labels = repository.state.value.games.mapNotNull { game ->
            PackageManagerHelper.getLabel(appContext, game.packageName)?.let { game.packageName to it }
        }.toMap()
        repository.updateGameNames(labels)
    }

    /** Removes games whose package is no longer installed. Must run on an IO dispatcher. */
    private fun pruneMissingGames(): List<String> {
        val missing = repository.state.value.games
            .filter { !PackageManagerHelper.isInstalled(appContext, it.packageName) }
            .map { it.packageName }
        if (missing.isNotEmpty()) {
            repository.removeGames(missing.toSet())
        }
        return missing
    }

    fun setSearchQuery(query: String) {
        local.update { it.copy(searchQuery = query) }
    }

    fun loadInstalledApps() {
        if (local.value.installedAppsLoading) return
        local.update { it.copy(installedAppsLoading = true) }
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                PackageManagerHelper.getLaunchableApps(appContext)
            }
            local.update { it.copy(installedApps = apps, installedAppsLoading = false) }
        }
    }

    fun addGames(packageNames: List<String>) {
        val requested = packageNames.distinct()
        if (requested.isEmpty()) return
        viewModelScope.launch {
            val entries = withContext(Dispatchers.IO) {
                val knownLabels = local.value.installedApps.associate { it.packageName to it.label }
                requested.mapNotNull { pkg ->
                    val label = knownLabels[pkg] ?: PackageManagerHelper.getLabel(appContext, pkg)
                    label?.let { GameEntry(pkg, it) }
                }
            }
            if (entries.isEmpty()) {
                emitMessage("Could not read the selected apps.")
                return@launch
            }
            val existing = repository.state.value.games.mapTo(HashSet()) { it.packageName }
            val addedCount = entries.count { existing.add(it.packageName) }
            repository.addGames(entries)
            if (addedCount > 0) {
                emitMessage(
                    if (addedCount == 1) "Added 1 game to your library."
                    else "Added $addedCount games to your library.",
                )
            }
        }
    }

    fun removeGame(packageName: String) {
        val name = repository.state.value.games.firstOrNull { it.packageName == packageName }?.name
            ?: packageName
        repository.removeGames(setOf(packageName))
        emitMessage("Removed $name from your library.")
    }

    fun selectGame(packageName: String) {
        repository.selectGame(packageName)
    }

    /** Single entry point for launching a game. Only the Start Game button calls this. */
    fun startSelectedGame() {
        val repo = repository.state.value
        val selected = repo.games
            .firstOrNull { it.packageName == repo.selectedPackage }
            ?.packageName
        if (selected == null) {
            emitMessage("Add a game first.")
            return
        }
        launchGame(selected)
    }

    fun clearRecent() {
        repository.clearRecent()
    }

    fun completeOnboarding() {
        repository.completeOnboarding()
        val connected = ShizukuManager.state.value == ShizukuConnectionState.CONNECTED
        if (connected) {
            repository.setShizukuIntroDecisionMade(true)
        } else {
            repository.setShizukuIntroPending(true)
        }
    }

    fun refreshShizuku() {
        viewModelScope.launch {
            ShizukuManager.refresh()
            applyPermissions(readPermissions())
        }
    }

    fun requestShizukuPermission() {
        ShizukuManager.requestPermission()
    }

    fun resolveShizukuIntro(accepted: Boolean) {
        repository.setShizukuIntroDecisionMade(true)
        repository.setShizukuIntroPending(false)
    }

    private fun launchGame(packageName: String) {
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                if (!PackageManagerHelper.isInstalled(appContext, packageName)) {
                    repository.removeGames(setOf(packageName))
                    return@withContext LaunchOutcome(
                        launchError = "This app is not installed. It was removed from your library.",
                    )
                }
                val wasActive = repository.state.value.sessionActive
                val sessionStarted = wasActive || GamingSessionService.start(appContext)
                val launchError = PackageManagerHelper.launchApp(appContext, packageName)
                if (launchError == null) {
                    repository.recordRecent(packageName, System.currentTimeMillis())
                    // Start the floating game booster overlay for the launched game.
                    if (SystemPermissions.hasOverlayPermission(appContext)) {
                        GameBoosterOverlayService.start(appContext, packageName)
                    }
                } else if (!wasActive && sessionStarted) {
                    GamingSessionService.stop(appContext)
                }
                LaunchOutcome(
                    launchError = launchError,
                    sessionStartFailed = !sessionStarted,
                )
            }
            if (outcome.sessionStartFailed) {
                emitMessage("The gaming session service could not start on this device.")
            }
            outcome.launchError?.let { emitMessage(it) }
        }
    }

    fun stopSession() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                GamingSessionService.stop(appContext)
            }
        }
    }

    fun openOverlaySettings() {
        if (!SystemPermissions.openOverlaySettings(appContext)) {
            emitMessage("Could not open the overlay settings screen.")
        }
    }

    fun openUsageAccessSettings() {
        if (!SystemPermissions.openUsageAccessSettings(appContext)) {
            emitMessage("Could not open the Usage Access settings screen.")
        }
    }

    fun openNotificationSettings() {
        if (!SystemPermissions.openNotificationSettings(appContext)) {
            emitMessage("Could not open the notification settings screen.")
        }
    }

    fun openWriteSettingsSettings() {
        if (!SystemPermissions.openWriteSettings(appContext)) {
            emitMessage("Could not open the Modify System Settings screen.")
        }
    }

    fun openAppDetails(packageName: String) {
        if (!SystemPermissions.openAppDetails(appContext, packageName)) {
            emitMessage("Could not open app details for this app.")
        }
    }

    private fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }
}
