package com.axonix.app.core

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build

data class ForegroundEvent(
    val packageName: String,
    val timestamp: Long,
)

/**
 * Reads UsageEvents and returns resume events for packages in the AXONIX game library.
 * The caller must check Usage Access before calling this helper.
 */
object UsageStatsHelper {

    fun findLibraryForegroundEvents(
        context: Context,
        since: Long,
        until: Long,
        libraryPackages: Set<String>,
    ): List<ForegroundEvent> {
        if (libraryPackages.isEmpty() || until <= since) return emptyList()
        val usageStats = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyList()
        val events = try {
            usageStats.queryEvents(since, until)
        } catch (_: Throwable) {
            return emptyList()
        }
        val result = ArrayList<ForegroundEvent>()
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            if (!events.getNextEvent(event)) break
            val pkg = event.packageName ?: continue
            if (pkg !in libraryPackages) continue
            val isResume = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            if (isResume) {
                result.add(ForegroundEvent(pkg, event.timeStamp))
            }
        }
        return result
    }
}
