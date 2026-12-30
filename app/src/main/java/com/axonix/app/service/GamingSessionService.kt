package com.axonix.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.axonix.app.MainActivity
import com.axonix.app.R
import com.axonix.app.core.SystemPermissions
import com.axonix.app.core.UsageStatsHelper
import com.axonix.app.data.AxonixRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service for an explicit, user-started Gaming Session.
 * It shows an ongoing notification and, only when Usage Access is granted,
 * records real foreground events for games in the AXONIX library.
 */
class GamingSessionService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null
    private val repository: AxonixRepository by lazy { AxonixRepository.getInstance(applicationContext) }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        repository.setSessionActive(true)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSession()
            return START_NOT_STICKY
        }
        return try {
            startForeground(NOTIFICATION_ID, buildNotification())
            startMonitoring()
            START_NOT_STICKY
        } catch (_: Throwable) {
            stopSelf()
            START_NOT_STICKY
        }
    }

    private fun startMonitoring() {
        if (monitorJob?.isActive == true) return
        monitorJob = serviceScope.launch {
            repository.load()
            var queryFrom = System.currentTimeMillis()
            while (isActive) {
                try {
                    val now = System.currentTimeMillis()
                    if (SystemPermissions.hasUsageAccess(applicationContext)) {
                        val library = repository.state.value.games.mapTo(HashSet()) { it.packageName }
                        if (library.isNotEmpty()) {
                            val events = UsageStatsHelper.findLibraryForegroundEvents(
                                context = applicationContext,
                                since = queryFrom,
                                until = now,
                                libraryPackages = library,
                            )
                            for (event in events) {
                                repository.recordRecent(event.packageName, event.timestamp)
                            }
                        }
                    }
                    queryFrom = now
                } catch (_: Throwable) {
                    queryFrom = System.currentTimeMillis()
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private fun stopSession() {
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Throwable) {
            // Ignore and stop the service anyway.
        }
        stopSelf()
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        serviceScope.cancel()
        repository.setSessionActive(false)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Gaming Session",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Shown while an AXONIX Gaming Session is active."
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
                setSound(null, null)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): android.app.Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val openPending = PendingIntent.getActivity(
            this,
            REQUEST_OPEN,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = Intent(this, GamingSessionService::class.java).setAction(ACTION_STOP)
        val stopPending = PendingIntent.getService(
            this,
            REQUEST_STOP,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_axonix_logo)
            .setContentTitle("Gaming Session active")
            .setContentText("AXONIX is tracking recent games while this session is on.")
            .setContentIntent(openPending)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "Stop Session", stopPending)
            .build()
    }

    companion object {
        const val ACTION_START = "com.axonix.app.action.START_SESSION"
        const val ACTION_STOP = "com.axonix.app.action.STOP_SESSION"
        private const val CHANNEL_ID = "axonix_gaming_session"
        private const val NOTIFICATION_ID = 1001
        private const val REQUEST_OPEN = 10
        private const val REQUEST_STOP = 11
        private const val POLL_INTERVAL_MS = 5_000L

        /** Must be called from a visible user action. Returns false when Android blocks the start. */
        fun start(context: Context): Boolean {
            return try {
                val intent = Intent(context, GamingSessionService::class.java).setAction(ACTION_START)
                ContextCompat.startForegroundService(context, intent)
                true
            } catch (_: Throwable) {
                false
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, GamingSessionService::class.java))
            } catch (_: Throwable) {
                // Nothing to stop.
            }
        }
    }
}
