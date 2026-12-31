package com.axonix.app.service

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.axonix.app.MainActivity
import com.axonix.app.R
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Single foreground service for the AXONIX in-game overlay.
 *
 * One floating ball and one left side feature panel per gaming session:
 * - The ball follows the finger, snaps to the nearest left or right edge on release, and after
 *   2 seconds of inactivity moves half off-screen with reduced opacity.
 * - A tap opens the left feature panel and hides the ball. A tap outside the panel or Android
 *   Back closes the panel and restores the ball to its last snapped position.
 * - The panel contains exactly the seven AXONIX tools, and nothing else.
 */
class GameBoosterOverlayService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var windowManager: WindowManager
    private var displayManager: DisplayManager? = null

    private var targetPackage: String? = null
    private var lastWidth = 0
    private var lastHeight = 0

    private var ballView: View? = null
    private var ballParams: WindowManager.LayoutParams? = null
    private var ballEdge = EDGE_RIGHT
    private var ballY = -1
    private var ballPartiallyHidden = false
    private var ballAnimator: ValueAnimator? = null
    private var dragging = false
    private var touchDownX = 0f
    private var touchDownY = 0f
    private var dragStartX = 0
    private var dragStartY = 0
    private var touchSlop = 0

    private var panelView: OverlayPanelView? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var panelAnimator: ValueAnimator? = null
    private var panelOpen = false
    private var panelClosing = false

    private var watchRunning = false
    private var sawTargetForeground = false
    private var otherForegroundCount = 0
    private var startedAtMillis = 0L

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            handler.post { onDisplayMetricsChanged() }
        }
    }

    private val inactivityRunnable = Runnable { hideBallPartially() }

    private val foregroundWatchRunnable = object : Runnable {
        override fun run() {
            if (!watchRunning) return
            if (!Settings.canDrawOverlays(this@GameBoosterOverlayService)) {
                stopSelf()
                return
            }
            if (checkForeground()) {
                handler.postDelayed(this, FOREGROUND_POLL_MS)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        displayManager = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        displayManager?.registerDisplayListener(displayListener, handler)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        val pkg = intent?.getStringExtra(EXTRA_TARGET_PACKAGE)
        if (pkg.isNullOrBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }
        targetPackage = pkg
        startForeground(NOTIF_ID, buildNotification())

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        // Only one ball and one panel per session.
        if (ballView != null) return START_NOT_STICKY

        val (w, h) = screenSize()
        lastWidth = w
        lastHeight = h
        if (ballY < 0) ballY = (h * 0.45f).roundToInt()
        showBall()
        startForegroundWatch()
        return START_NOT_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        handler.post { onDisplayMetricsChanged() }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopForegroundWatch()
        cancelBallAnimator()
        cancelPanelAnimator()
        try {
            displayManager?.unregisterDisplayListener(displayListener)
        } catch (_: Throwable) {
        }
        removeAllWindows()
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Throwable) {
        }
        super.onDestroy()
    }

    // ---------- Floating ball ----------

    private fun showBall() {
        val size = ballSizePx()
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_axonix_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "AXONIX game tools"
        }
        val container = FrameLayout(this).apply {
            background = ContextCompat.getDrawable(this@GameBoosterOverlayService, R.drawable.bg_ball_glow)
            contentDescription = "AXONIX game tools"
            addView(
                logo,
                FrameLayout.LayoutParams(size, size).apply {
                    val inset = dp(13)
                    setMargins(inset, inset, inset, inset)
                },
            )
        }
        val params = WindowManager.LayoutParams(
            size,
            size,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = snappedX(ballEdge)
            y = ballY.coerceIn(0, (lastHeight - size).coerceAtLeast(0))
        }

        return try {
            windowManager.addView(container, params)
            ballView = container
            ballParams = params
            ballPartiallyHidden = false
            container.setOnTouchListener(ballTouchListener)
            // Subtle appear animation.
            container.alpha = 0f
            container.animate().alpha(1f).setDuration(160L).start()
            scheduleInactivity()
        } catch (_: Throwable) {
            stopSelf()
        }
    }

    private val ballTouchListener = View.OnTouchListener { view, event ->
        val params = ballParams ?: return@OnTouchListener false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                cancelInactivity()
                cancelBallAnimator()
                if (ballPartiallyHidden) restoreBallImmediately()
                dragging = false
                touchDownX = event.rawX
                touchDownY = event.rawY
                dragStartX = params.x
                dragStartY = params.y
                true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - touchDownX
                val dy = event.rawY - touchDownY
                if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                    dragging = true
                    view.animate().cancel()
                    view.alpha = 1f
                }
                if (dragging) {
                    val size = ballSizePx()
                    params.x = (dragStartX + dx).roundToInt().coerceIn(0, (lastWidth - size).coerceAtLeast(0))
                    params.y = (dragStartY + dy).roundToInt().coerceIn(0, (lastHeight - size).coerceAtLeast(0))
                    tryUpdate(view, params)
                }
                true
            }

            MotionEvent.ACTION_UP -> {
                if (dragging) {
                    dragging = false
                    snapBallToNearestEdge()
                } else {
                    openPanel()
                }
                true
            }

            MotionEvent.ACTION_CANCEL -> {
                if (dragging) {
                    dragging = false
                    snapBallToNearestEdge()
                } else {
                    scheduleInactivity()
                }
                true
            }

            else -> false
        }
    }

    private fun ballSizePx(): Int = dp(56)

    private fun snappedX(edge: Int): Int {
        val size = ballSizePx()
        return if (edge == EDGE_LEFT) 0 else (lastWidth - size).coerceAtLeast(0)
    }

    private fun restoreBallImmediately() {
        val view = ballView ?: return
        val params = ballParams ?: return
        cancelBallAnimator()
        ballPartiallyHidden = false
        params.x = snappedX(ballEdge)
        params.y = ballY.coerceIn(0, (lastHeight - ballSizePx()).coerceAtLeast(0))
        view.alpha = 1f
        tryUpdate(view, params)
    }

    private fun snapBallToNearestEdge() {
        val params = ballParams ?: return
        val size = ballSizePx()
        val centerX = params.x + size / 2f
        ballEdge = if (centerX < lastWidth / 2f) EDGE_LEFT else EDGE_RIGHT
        params.y = params.y.coerceIn(0, (lastHeight - size).coerceAtLeast(0))
        ballY = params.y
        ballPartiallyHidden = false
        animateBallTo(snappedX(ballEdge), 1f, SNAP_DURATION_MS) { scheduleInactivity() }
    }

    private fun animateBallTo(
        targetX: Int,
        targetAlpha: Float,
        durationMs: Long,
        onEnd: (() -> Unit)?,
    ) {
        val view = ballView ?: return
        val params = ballParams ?: return
        cancelBallAnimator()
        val startX = params.x.toFloat()
        val startAlpha = view.alpha
        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
            interpolator = DecelerateInterpolator()
            addUpdateListener { animation ->
                val t = animation.animatedValue as Float
                params.x = (startX + (targetX - startX) * t).roundToInt()
                view.alpha = startAlpha + (targetAlpha - startAlpha) * t
                tryUpdate(view, params)
            }
        }
        animator.addListener(object : AnimatorListenerAdapter() {
            private var cancelled = false
            override fun onAnimationCancel(animation: Animator) {
                cancelled = true
            }

            override fun onAnimationEnd(animation: Animator) {
                if (ballAnimator == animation) ballAnimator = null
                if (!cancelled) {
                    params.x = targetX
                    view.alpha = targetAlpha
                    tryUpdate(view, params)
                    onEnd?.invoke()
                }
            }
        })
        ballAnimator = animator
        animator.start()
    }

    private fun cancelBallAnimator() {
        ballAnimator?.cancel()
        ballAnimator = null
    }

    private fun scheduleInactivity() {
        handler.removeCallbacks(inactivityRunnable)
        if (panelOpen || panelClosing || dragging) return
        val view = ballView ?: return
        if (view.visibility != View.VISIBLE) return
        handler.postDelayed(inactivityRunnable, INACTIVITY_DELAY_MS)
    }

    private fun cancelInactivity() {
        handler.removeCallbacks(inactivityRunnable)
    }

    private fun hideBallPartially() {
        if (panelOpen || panelClosing || dragging) return
        val view = ballView ?: return
        if (view.visibility != View.VISIBLE) return
        cancelBallAnimator()
        val size = ballSizePx()
        val hiddenX = if (ballEdge == EDGE_LEFT) -size / 2 else lastWidth - size / 2
        ballPartiallyHidden = true
        animateBallTo(hiddenX, PARTIAL_ALPHA, HIDE_DURATION_MS, null)
    }

    // ---------- Feature panel ----------

    private fun openPanel() {
        if (panelOpen || panelClosing) return
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        val ball = ballView ?: return
        val params = ballParams ?: return
        cancelInactivity()
        cancelBallAnimator()
        dragging = false
        ballPartiallyHidden = false

        // Hide the ball while the panel is open, keeping its remembered snapped position.
        params.x = snappedX(ballEdge)
        params.y = ballY.coerceIn(0, (lastHeight - ballSizePx()).coerceAtLeast(0))
        params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        ball.alpha = 1f
        ball.visibility = View.INVISIBLE
        tryUpdate(ball, params)

        val (w, h) = screenSize()
        lastWidth = w
        lastHeight = h
        val panelWidth = panelWidthFor(w)

        val panel = OverlayPanelView(
            context = this,
            onFeatureSelected = ::onFeatureSelected,
            onDismiss = ::closePanel,
        )
        val panelLp = WindowManager.LayoutParams(
            panelWidth,
            h,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = -panelWidth
            y = 0
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED
        }

        try {
            windowManager.addView(panel, panelLp)
        } catch (_: Throwable) {
            restoreBallAfterPanel()
            return
        }
        panelView = panel
        panelParams = panelLp
        panelOpen = true
        animatePanelX(from = -panelWidth, to = 0, durationMs = OPEN_DURATION_MS)
    }

    private fun closePanel() {
        if (!panelOpen || panelClosing) return
        val panel = panelView
        val params = panelParams
        if (panel == null || params == null) {
            removePanelImmediately()
            restoreBallAfterPanel()
            return
        }
        panelClosing = true
        val panelWidth = params.width
        animatePanelX(from = params.x, to = -panelWidth, durationMs = CLOSE_DURATION_MS) {
            removePanelImmediately()
            restoreBallAfterPanel()
        }
    }

    private fun animatePanelX(from: Int, to: Int, durationMs: Long, onEnd: (() -> Unit)? = null) {
        val view = panelView ?: return
        val params = panelParams ?: return
        cancelPanelAnimator()
        val animator = ValueAnimator.ofFloat(from.toFloat(), to.toFloat()).apply {
            duration = durationMs
            interpolator = if (to == 0) DecelerateInterpolator() else AccelerateInterpolator()
            addUpdateListener { animation ->
                params.x = (animation.animatedValue as Float).roundToInt()
                tryUpdate(view, params)
            }
        }
        animator.addListener(object : AnimatorListenerAdapter() {
            private var cancelled = false
            override fun onAnimationCancel(animation: Animator) {
                cancelled = true
            }

            override fun onAnimationEnd(animation: Animator) {
                if (panelAnimator == animation) panelAnimator = null
                if (!cancelled) onEnd?.invoke()
            }
        })
        panelAnimator = animator
        animator.start()
    }

    private fun cancelPanelAnimator() {
        panelAnimator?.cancel()
        panelAnimator = null
    }

    private fun removePanelImmediately() {
        cancelPanelAnimator()
        val view = panelView
        if (view != null) {
            try {
                windowManager.removeView(view)
            } catch (_: Throwable) {
            }
        }
        panelView = null
        panelParams = null
        panelOpen = false
        panelClosing = false
    }

    private fun restoreBallAfterPanel() {
        val ball = ballView ?: return
        val params = ballParams ?: return
        val (w, h) = screenSize()
        lastWidth = w
        lastHeight = h
        val size = ballSizePx()
        ballY = ballY.coerceIn(0, (h - size).coerceAtLeast(0))
        val targetX = snappedX(ballEdge)
        // Glide back in from the edge to the remembered snapped position.
        val edgeOffset = dp(14)
        params.x = if (ballEdge == EDGE_LEFT) -edgeOffset else (w - size + edgeOffset)
        params.y = ballY
        params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        ball.visibility = View.VISIBLE
        ball.alpha = 0f
        tryUpdate(ball, params)
        ballPartiallyHidden = false
        animateBallTo(targetX, 1f, RESTORE_DURATION_MS) { scheduleInactivity() }
    }

    /** Opens the existing AXONIX tool destination for the tapped feature. */
    private fun onFeatureSelected(featureKey: String) {
        cancelInactivity()
        cancelBallAnimator()
        removePanelImmediately()
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP,
            )
            putExtra(MainActivity.EXTRA_OPEN_FEATURE, featureKey)
        }
        try {
            startActivity(intent)
        } catch (_: Throwable) {
        }
        stopSelf()
    }

    // ---------- Display and lifecycle ----------

    private fun onDisplayMetricsChanged() {
        val (w, h) = screenSize()
        if (w == lastWidth && h == lastHeight) return
        lastWidth = w
        lastHeight = h
        cancelInactivity()
        cancelBallAnimator()
        dragging = false
        if (panelOpen || panelClosing) {
            removePanelImmediately()
            restoreBallAfterPanel()
            return
        }
        val view = ballView ?: return
        val params = ballParams ?: return
        val size = ballSizePx()
        ballY = ballY.coerceIn(0, (h - size).coerceAtLeast(0))
        params.y = ballY
        params.x = when {
            ballPartiallyHidden && ballEdge == EDGE_LEFT -> -size / 2
            ballPartiallyHidden -> w - size / 2
            else -> snappedX(ballEdge)
        }
        tryUpdate(view, params)
        if (!ballPartiallyHidden) scheduleInactivity()
    }

    private fun panelWidthFor(screenWidth: Int): Int {
        val desired = (screenWidth * 0.40f).roundToInt()
        val maxByScreen = (screenWidth * 0.46f).roundToInt()
        val minWidth = minOf(dp(232), maxByScreen)
        val maxWidth = minOf(dp(430), maxByScreen)
        return desired.coerceIn(minWidth, maxWidth)
    }

    private fun screenSize(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val metrics = android.util.DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(metrics)
            metrics.widthPixels to metrics.heightPixels
        }
    }

    private fun removeAllWindows() {
        cancelBallAnimator()
        cancelPanelAnimator()
        panelView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Throwable) {
            }
        }
        ballView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Throwable) {
            }
        }
        panelView = null
        panelParams = null
        ballView = null
        ballParams = null
        panelOpen = false
        panelClosing = false
    }

    // ---------- Foreground watcher ----------

    private fun startForegroundWatch() {
        if (!hasUsageAccess()) return
        watchRunning = true
        sawTargetForeground = false
        otherForegroundCount = 0
        startedAtMillis = System.currentTimeMillis()
        handler.removeCallbacks(foregroundWatchRunnable)
        handler.postDelayed(foregroundWatchRunnable, FOREGROUND_POLL_MS)
    }

    private fun stopForegroundWatch() {
        watchRunning = false
        handler.removeCallbacks(foregroundWatchRunnable)
    }

    /** Returns true to keep watching, false when the watcher stopped the service. */
    private fun checkForeground(): Boolean {
        val target = targetPackage ?: return false
        val foreground = latestForegroundPackage()
        if (foreground == null) {
            // Usage Access is unavailable or no recent event: rely on the app resume hook.
            return true
        }
        if (foreground == target) {
            sawTargetForeground = true
            otherForegroundCount = 0
            return true
        }
        if (foreground == packageName) {
            if (sawTargetForeground) {
                stopSelf()
                return false
            }
            // AXONIX is still launching the game. Wait briefly for the game to come forward.
            if (System.currentTimeMillis() - startedAtMillis > LAUNCH_GRACE_MS) {
                stopSelf()
                return false
            }
            return true
        }
        if (!sawTargetForeground) {
            if (System.currentTimeMillis() - startedAtMillis > LAUNCH_GRACE_MS) {
                stopSelf()
                return false
            }
            return true
        }
        otherForegroundCount++
        if (otherForegroundCount >= OTHER_APP_STOP_POLLS) {
            stopSelf()
            return false
        }
        return true
    }

    private fun hasUsageAccess(): Boolean {
        return try {
            val appOps = getSystemService(Context.APP_OPS_SERVICE) as? android.app.AppOpsManager
                ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(),
                    packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(),
                    packageName,
                )
            }
            mode == android.app.AppOpsManager.MODE_ALLOWED
        } catch (_: Throwable) {
            false
        }
    }

    private fun latestForegroundPackage(): String? {
        val usageStats = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return null
        val now = System.currentTimeMillis()
        val events = try {
            usageStats.queryEvents(now - FOREGROUND_EVENT_WINDOW_MS, now)
        } catch (_: Throwable) {
            return null
        }
        val event = UsageEvents.Event()
        var latestPackage: String? = null
        var latestTime = 0L
        while (events.hasNextEvent()) {
            if (!events.getNextEvent(event)) break
            val pkg = event.packageName ?: continue
            val isResumed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            if (isResumed && event.timeStamp >= latestTime) {
                latestTime = event.timeStamp
                latestPackage = pkg
            }
        }
        return latestPackage
    }

    // ---------- Helpers ----------

    private fun tryUpdate(view: View, params: WindowManager.LayoutParams) {
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: Throwable) {
        }
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL,
                "AXONIX In-Game Overlay",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Shown while the AXONIX floating game tools overlay is active."
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
                setSound(null, null)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = Intent(this, GameBoosterOverlayService::class.java).setAction(ACTION_STOP)
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_axonix_logo)
            .setContentTitle("AXONIX Game Tools")
            .setContentText("Floating overlay active over your game.")
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    companion object {
        const val EXTRA_TARGET_PACKAGE = "target_package"
        const val ACTION_STOP = "com.axonix.app.action.STOP_OVERLAY"
        private const val NOTIF_ID = 42
        private const val CHANNEL = "axonix_overlay"
        private const val EDGE_LEFT = 0
        private const val EDGE_RIGHT = 1
        private const val INACTIVITY_DELAY_MS = 2_000L
        private const val SNAP_DURATION_MS = 170L
        private const val HIDE_DURATION_MS = 180L
        private const val RESTORE_DURATION_MS = 160L
        private const val OPEN_DURATION_MS = 260L
        private const val CLOSE_DURATION_MS = 200L
        private const val PARTIAL_ALPHA = 0.45f
        private const val FOREGROUND_POLL_MS = 1_500L
        private const val FOREGROUND_EVENT_WINDOW_MS = 4_000L
        private const val LAUNCH_GRACE_MS = 15_000L
        private const val OTHER_APP_STOP_POLLS = 2

        fun start(context: Context, targetPackage: String) {
            val intent = Intent(context, GameBoosterOverlayService::class.java)
                .putExtra(EXTRA_TARGET_PACKAGE, targetPackage)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, GameBoosterOverlayService::class.java))
            } catch (_: Throwable) {
            }
        }
    }
}
