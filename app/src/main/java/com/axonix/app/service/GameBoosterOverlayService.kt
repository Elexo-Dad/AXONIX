package com.axonix.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.axonix.app.MainActivity
import com.axonix.app.R
import com.axonix.app.core.ShizukuManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Foreground service hosting the AXONIX floating game booster overlay.
 *
 * It shows a draggable AXONIX-logo ball over the launched game. Tapping the ball
 * hides it and slides in a left and a right feature panel, leaving a transparent
 * centre gameplay viewport. Tapping the small centre close zone slides both panels
 * out and restores the ball.
 */
class GameBoosterOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val handler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var displayManager: android.hardware.display.DisplayManager? = null

    private var ballView: View? = null
    private var ballParams: WindowManager.LayoutParams? = null
    private var leftPanelView: View? = null
    private var leftParams: WindowManager.LayoutParams? = null
    private var rightPanelView: View? = null
    private var rightParams: WindowManager.LayoutParams? = null
    private var closeZoneView: View? = null
    private var closeZoneParams: WindowManager.LayoutParams? = null

    private var targetPackage: String? = null
    private var ballX = 0
    private var ballY = 0
    private var panelOpen = false

    private var freqJob: Job? = null

    private val displayListener = object : android.hardware.display.DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) { }
        override fun onDisplayRemoved(displayId: Int) { }
        override fun onDisplayChanged(displayId: Int) { repositionAfterRotation() }
    }

    private fun repositionAfterRotation() {
        val wm = windowManager ?: return
        if (panelOpen) {
            closePanels()
            return
        }
        ballParams?.let { p ->
            clampBall(p)
            ballView?.let { v -> try { wm.updateViewLayout(v, p) } catch (_: Throwable) { } }
            saveBall(p)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        displayManager = getSystemService(Context.DISPLAY_SERVICE) as? android.hardware.display.DisplayManager
        displayManager?.registerDisplayListener(displayListener, handler)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        targetPackage = intent?.getStringExtra(EXTRA_TARGET_PACKAGE)
        startForeground(NOTIF_ID, buildNotification())
        // Restore saved ball position.
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        ballX = prefs.getInt(KEY_BALL_X, 0)
        ballY = prefs.getInt(KEY_BALL_Y, 0)
        if (ballView == null) {
            showBall()
        }
        startForegroundWatcher()
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        try { displayManager?.unregisterDisplayListener(displayListener) } catch (_: Throwable) { }
        scope.cancel()
        removeAllViews()
    }

    // ---------- Ball ----------

    private fun showBall() {
        val wm = windowManager ?: return
        val size = dp(56)
        val iv = ImageView(this).apply {
            setImageResource(R.drawable.ic_axonix_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            // Circular clip via background handled by container
        }
        val container = FrameLayout(this).apply {
            background = null
            addView(iv, FrameLayout.LayoutParams(size, size))
        }
        // Circular shape + orange glow via a simple oval background
        // Circular ball with orange edge glow.
        val bg = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.OVAL
            setColor(0xFF080808.toInt())
            setStroke(dp(2), 0xFFFF6A00.toInt())
        }
        container.background = bg
        val params = WindowManager.LayoutParams(
            size, size,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = if (ballX == 0 && ballY == 0) 0 else ballX
            y = if (ballX == 0 && ballY == 0) 100 else ballY
        }
        // Ensure within bounds
        clampBall(params)
        wm.addView(container, params)
        ballView = container
        ballParams = params

        // Drag handling
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false
        container.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downX).toInt()
                    val dy = (event.rawY - downY).toInt()
                    if (abs(dx) > 8 || abs(dy) > 8) moved = true
                    params.x = startX + dx
                    params.y = startY + dy
                    clampBall(params)
                    wm.updateViewLayout(container, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        // Tap: open panels
                        openPanels()
                    } else {
                        snapBall(params)
                        wm.updateViewLayout(container, params)
                        saveBall(params)
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun clampBall(params: WindowManager.LayoutParams) {
        val dm = resources.displayMetrics
        val size = dp(56)
        if (params.x < 0) params.x = 0
        if (params.y < 0) params.y = 0
        if (params.x > dm.widthPixels - size) params.x = dm.widthPixels - size
        if (params.y > dm.heightPixels - size) params.y = dm.heightPixels - size
    }

    private fun snapBall(params: WindowManager.LayoutParams) {
        val dm = resources.displayMetrics
        val mid = dm.widthPixels / 2
        params.x = if (params.x + dp(28) < mid) 0 else dm.widthPixels - dp(56)
    }

    private fun saveBall(params: WindowManager.LayoutParams) {
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_BALL_X, params.x)
            .putInt(KEY_BALL_Y, params.y)
            .apply()
        ballX = params.x
        ballY = params.y
    }

    // ---------- Panels ----------

    private fun openPanels() {
        if (panelOpen) return
        val wm = windowManager ?: return
        val ball = ballView ?: return
        // Hide ball
        ball.visibility = View.GONE
        // Remove ball touch? keep view but invisible & not touchable
        val bParams = ballParams
        if (bParams != null) {
            bParams.flags = bParams.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            try { wm.updateViewLayout(ball, bParams) } catch (_: Throwable) { }
        }

        val dm = resources.displayMetrics
        val panelW = (dm.widthPixels * 0.22f).toInt().coerceAtLeast(dp(180))
        val fullH = dm.heightPixels

        // Left panel
        val left = buildLeftPanel(panelW, fullH)
        val lParams = WindowManager.LayoutParams(
            panelW, fullH,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = -panelW
            y = 0
        }
        wm.addView(left, lParams)
        leftPanelView = left
        leftParams = lParams

        // Right panel
        val right = buildRightPanel(panelW, fullH)
        val rParams = WindowManager.LayoutParams(
            panelW, fullH,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = -panelW  // from right edge; using END gravity + negative x? We'll position via x from right
            y = 0
        }
        // With END gravity, x is offset from right edge. Start off-screen: x = -panelW? Actually to hide, move right by panelW.
        rParams.x = -panelW
        wm.addView(right, rParams)
        rightPanelView = right
        rightParams = rParams

        // Close zone (small centered)
        val cz = buildCloseZone()
        val czSize = dp(48)
        val cParams = WindowManager.LayoutParams(
            czSize, czSize,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.CENTER
            x = 0
            y = 0
        }
        wm.addView(cz, cParams)
        closeZoneView = cz
        closeZoneParams = cParams

        panelOpen = true

        // Animate panels in
        animateIn(left, lParams, fromX = -panelW, toX = 0, wm)
        animateInRight(right, rParams, panelW, wm)

        // Start freq polling
        startFreqPolling(left, right)
    }

    private fun animateIn(view: View, params: WindowManager.LayoutParams, fromX: Int, toX: Int, wm: WindowManager) {
        val steps = 12
        var i = 0
        val runnable = object : Runnable {
            override fun run() {
                if (i >= steps) return
                i++
                val t = i.toFloat() / steps
                params.x = (fromX + (toX - fromX) * t).toInt()
                try { wm.updateViewLayout(view, params) } catch (_: Throwable) { }
                if (i < steps) handler.postDelayed(this, 16)
            }
        }
        handler.post(runnable)
    }

    private fun animateInRight(view: View, params: WindowManager.LayoutParams, panelW: Int, wm: WindowManager) {
        // With END gravity, x offset from right. Start -panelW (hidden right), to 0.
        var i = 0
        val steps = 12
        val runnable = object : Runnable {
            override fun run() {
                if (i >= steps) return
                i++
                val t = i.toFloat() / steps
                params.x = (-panelW + panelW * t).toInt()  // -panelW -> 0
                try { wm.updateViewLayout(view, params) } catch (_: Throwable) { }
                if (i < steps) handler.postDelayed(this, 16)
            }
        }
        handler.post(runnable)
    }

    private fun closePanels() {
        if (!panelOpen) return
        val wm = windowManager ?: return
        val left = leftPanelView
        val right = rightPanelView
        val lParams = leftParams
        val rParams = rightParams
        val panelWLeft = lParams?.width ?: dp(180)
        val panelWRight = rParams?.width ?: dp(180)

        stopFreqPolling()

        // Animate out
        if (left != null && lParams != null) {
            var i = 0
            val steps = 12
            val runnable = object : Runnable {
                override fun run() {
                    if (i >= steps) {
                        try { wm.removeView(left) } catch (_: Throwable) { }
                        return
                    }
                    i++
                    val t = i.toFloat() / steps
                    lParams.x = (0 - panelWLeft * t).toInt()
                    try { wm.updateViewLayout(left, lParams) } catch (_: Throwable) { }
                    if (i < steps) handler.postDelayed(this, 16)
                }
            }
            handler.post(runnable)
        }
        if (right != null && rParams != null) {
            var i = 0
            val steps = 12
            val runnable = object : Runnable {
                override fun run() {
                    if (i >= steps) {
                        try { wm.removeView(right) } catch (_: Throwable) { }
                        return
                    }
                    i++
                    val t = i.toFloat() / steps
                    rParams.x = (0 - panelWRight * t).toInt()
                    try { wm.updateViewLayout(right, rParams) } catch (_: Throwable) { }
                    if (i < steps) handler.postDelayed(this, 16)
                }
            }
            handler.post(runnable)
        }

        // Remove close zone
        closeZoneView?.let { v -> try { wm.removeView(v) } catch (_: Throwable) { } }
        closeZoneView = null
        closeZoneParams = null

        leftPanelView = null
        leftParams = null
        rightPanelView = null
        rightParams = null
        panelOpen = false

        // Show ball again
        handler.postDelayed({
            ballView?.visibility = View.VISIBLE
            ballParams?.let { p ->
                p.flags = p.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
                ballView?.let { v -> try { wm.updateViewLayout(v, p) } catch (_: Throwable) { } }
            }
        }, 220)
    }

    // ---------- Panel builders ----------

    private fun buildLeftPanel(w: Int, h: Int): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xE6080808.toInt())
            setPadding(dp(12), dp(16), dp(12), dp(16))
        }
        // Title
        root.addView(makeTitle("CPU"))
        // CPU gauge text
        val cpuText = TextView(this).apply {
            text = "N/A"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 18f
        }
        root.addView(cpuText)
        cpuText.tag = TAG_CPU
        // Volume
        root.addView(makeLabel("Volume"))
        val volSeek = SeekBar(this)
        val am = getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        val maxVol = am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
        val curVol = am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
        volSeek.max = maxVol
        volSeek.progress = curVol
        volSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, progress, 0)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        root.addView(volSeek)
        // Store refs
        root.tag = cpuText
        return root
    }

    private fun buildRightPanel(w: Int, h: Int): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xE6080808.toInt())
            setPadding(dp(12), dp(16), dp(12), dp(16))
        }
        root.addView(makeTitle("GPU"))
        val gpuText = TextView(this).apply {
            text = "N/A"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 18f
        }
        root.addView(gpuText)
        gpuText.tag = TAG_GPU
        // Brightness
        root.addView(makeLabel("Brightness"))
        val brightSeek = SeekBar(this)
        brightSeek.max = 255
        brightSeek.progress = try { Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS) } catch (_: Throwable) { 128 }
        brightSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    if (Settings.System.canWrite(this@GameBoosterOverlayService)) {
                        Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, progress.coerceIn(1, 255))
                    } else {
                        // Open settings
                        try { startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) { }
                    }
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        root.addView(brightSeek)
        root.tag = gpuText
        return root
    }

    private fun buildCloseZone(): View {
        val v = View(this)
        v.setBackgroundColor(0x00000000)
        v.setOnClickListener { closePanels() }
        return v
    }

    private fun makeTitle(t: String): TextView = TextView(this).apply {
        text = t
        setTextColor(0xFFFF6A00.toInt())
        textSize = 16f
    }

    private fun makeLabel(t: String): TextView = TextView(this).apply {
        text = t
        setTextColor(0xFFBFC3C8.toInt())
        textSize = 12f
    }

    // ---------- Freq polling ----------

    private fun startFreqPolling(left: View, right: View) {
        freqJob?.cancel()
        freqJob = scope.launch {
            while (isActive && panelOpen) {
                val cpu = readCpuFreq()
                val gpu = readGpuFreq()
                val cpuTv = findTagged(left, TAG_CPU) as? TextView
                val gpuTv = findTagged(right, TAG_GPU) as? TextView
                cpuTv?.text = cpu
                gpuTv?.text = gpu
                delay(1000)
            }
        }
    }

    private fun stopFreqPolling() {
        freqJob?.cancel()
        freqJob = null
    }

    private fun findTagged(root: View, tag: String): View? {
        if (root.tag == tag) return root
        if (root is android.view.ViewGroup) {
            for (i in 0 until root.childCount) {
                val r = findTagged(root.getChildAt(i), tag)
                if (r != null) return r
            }
        }
        return null
    }

    // ---------- Freq reading ----------

    private fun readCpuFreq(): String {
        return try {
            var maxKhz = 0L
            for (i in 0..15) {
                val path = "/sys/devices/system/cpu/cpufreq/policy$i/scaling_cur_freq"
                val out = runSh("cat $path 2>/dev/null")
                val v = out.trim().toLongOrNull()
                if (v != null && v > maxKhz) maxKhz = v
            }
            if (maxKhz <= 0) {
                // fallback: try cpu0
                val out = runSh("cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq 2>/dev/null")
                val v = out.trim().toLongOrNull()
                if (v != null && v > 0) formatFreq(v * 1000) else "N/A"
            } else {
                formatFreq(maxKhz * 1000)
            }
        } catch (_: Throwable) {
            "N/A"
        }
    }

    private fun readGpuFreq(): String {
        return try {
            val candidatePaths = listOf(
                "/sys/class/kgsl/kgsl-3d0/gpuclk",
                "/sys/class/kgsl/kgsl-3d0/devfreq/cur_freq",
                "/sys/class/devfreq/gpufreq/cur_freq",
                "/sys/class/devfreq/cur_freq",
            )
            var found = 0L
            for (p in candidatePaths) {
                val out = runSh("cat $p 2>/dev/null")
                val v = out.trim().toLongOrNull()
                if (v != null && v > found) found = v
            }
            // Try mali via glob by listing devfreq dirs
            if (found <= 0) {
                val dirs = runSh("ls /sys/class/devfreq/ 2>/dev/null")
                for (d in dirs.lines()) {
                    if (d.isBlank()) continue
                    val out = runSh("cat /sys/class/devfreq/$d/cur_freq 2>/dev/null")
                    val v = out.trim().toLongOrNull()
                    if (v != null && v > found) found = v
                }
            }
            if (found <= 0) "N/A" else formatFreq(found)
        } catch (_: Throwable) {
            "N/A"
        }
    }

    private fun formatFreq(hz: Long): String {
        return when {
            hz >= 1_000_000_000L -> String.format("%.2f GHz", hz / 1_000_000_000.0)
            hz >= 1_000_000L -> String.format("%.0f MHz", hz / 1_000_000.0)
            hz >= 1_000L -> String.format("%.0f MHz", hz / 1_000.0)
            else -> "$hz MHz"
        }
    }

    // ---------- Shizuku process helper ----------

    private fun runSh(cmd: String): String {
        return try {
            if (ShizukuManager.isReady()) {
                val p = ShizukuProcess.run(arrayOf("sh", "-c", cmd))
                val out = p.inputStream.bufferedReader().readText()
                p.waitFor()
                out
            } else {
                // Try direct
                val p = Runtime.getRuntime().exec(arrayOf("sh", "-c", cmd))
                val out = p.inputStream.bufferedReader().readText()
                p.waitFor()
                out
            }
        } catch (_: Throwable) {
            ""
        }
    }

    // ---------- Foreground watcher ----------

    private fun startForegroundWatcher() {
        scope.launch {
            while (isActive) {
                delay(2000)
                val tp = targetPackage ?: break
                // If AXONIX is foreground, stop
                val fg = currentForegroundPackage()
                if (fg == packageName) {
                    stopSelf()
                    break
                }
                // If target game no longer foreground and something else (not null), stop
                if (fg != null && fg != tp && fg != packageName) {
                    // allow brief switches; stop after? Stop immediately for safety
                    stopSelf()
                    break
                }
            }
        }
    }

    private fun currentForegroundPackage(): String? {
        return try {
            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? android.app.usage.UsageStatsManager
            val now = System.currentTimeMillis()
            val stats = usm?.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_DAILY, now - 5000, now)
            stats?.maxByOrNull { it.lastTimeUsed }?.packageName
        } catch (_: Throwable) {
            null
        }
    }

    // ---------- Cleanup ----------

    private fun removeAllViews() {
        val wm = windowManager ?: return
        listOf(ballView, leftPanelView, rightPanelView, closeZoneView).forEach { v ->
            v?.let { try { wm.removeView(it) } catch (_: Throwable) { } }
        }
        ballView = null
        leftPanelView = null
        rightPanelView = null
        closeZoneView = null
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL, "AXONIX Booster", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        }
    }

    private fun buildNotification(): Notification {
        val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL)
            .setContentTitle("AXONIX Game Booster")
            .setContentText("Overlay active")
            .setSmallIcon(R.drawable.ic_axonix_logo)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val EXTRA_TARGET_PACKAGE = "target_package"
        private const val NOTIF_ID = 42
        private const val CHANNEL = "axonix_booster"
        private const val PREFS = "axonix_booster"
        private const val KEY_BALL_X = "ball_x"
        private const val KEY_BALL_Y = "ball_y"
        private const val TAG_CPU = "tag_cpu"
        private const val TAG_GPU = "tag_gpu"

        fun start(context: Context, targetPackage: String) {
            val i = Intent(context, GameBoosterOverlayService::class.java)
            i.putExtra(EXTRA_TARGET_PACKAGE, targetPackage)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(i)
            } else {
                context.startService(i)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, GameBoosterOverlayService::class.java))
        }
    }
}

// Shizuku process helper object
object ShizukuProcess {
    fun run(cmd: Array<String>): Process {
        return try {
            if (ShizukuManager.isReady()) {
                // Use reflection to call Shizuku.newProcess
                val cls = Class.forName("rikka.shizuku.Shizuku")
                val m = cls.getMethod("newProcess", Array<String>::class.java, Array<String>::class.java, java.io.File::class.java)
                m.invoke(null, cmd, null, null) as Process
            } else {
                Runtime.getRuntime().exec(cmd)
            }
        } catch (_: Throwable) {
            Runtime.getRuntime().exec(cmd)
        }
    }
}
