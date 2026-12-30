package com.axonix.app.ui.splash

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.axonix.app.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Full-screen cinematic AXONIX launch sequence.
 *
 * It is drawn above the real Compose dashboard. When the mechanical doors open, the
 * overlay becomes transparent in the centre so the already loaded dashboard shows through.
 * The view is removed from the composition when the sequence ends.
 */
class AxonixSplashView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    var onFinished: (() -> Unit)? = null

    private val density = resources.displayMetrics.density
    private val dp: Float get() = density

    private var elapsedMs = 0f
    private var animator: ValueAnimator? = null
    private var started = false
    private var finished = false

    private var w = 0f
    private var h = 0f
    private var cx = 0f
    private var cy = 0f
    private var doorW = 0f
    private var doorOverscan = 0f
    private var doorTravel = 0f
    private var lockR = 0f
    private var traceWidth = 0f
    private var wordWidth = 0f

    private var logoBitmap: Bitmap? = null

    // Reusable paints. Nothing is allocated in onDraw.
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
        strokeJoin = Paint.Join.MITER
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val tracePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    // Oxanium ExtraBold for the AXONIX wordmark, loaded once from the bundled font.
    private val wordTypeface: Typeface =
        try {
            ResourcesCompat.getFont(context, R.font.oxanium_extrabold)
                ?: Typeface.create("sans-serif-black", Typeface.NORMAL)
        } catch (_: Throwable) {
            Typeface.create("sans-serif-black", Typeface.NORMAL)
        }

    // Subtle forward slant matches the selected hero headings in the Compose UI.
    private val wordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = wordTypeface
        textSkewX = -0.16f
    }
    private val wordGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = wordTypeface
        textSkewX = -0.16f
        color = ORANGE
    }
    private val wordSweepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = wordTypeface
        textSkewX = -0.16f
        color = 0xFFFFE0C4.toInt()
    }
    private val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private val ovalRect = RectF()
    private val tempRect = RectF()
    private val segmentPath = Path()
    private val pathMeasure = PathMeasure()
    private val drawableDest = RectF()

    private var doorGradient: LinearGradient? = null

    // Door geometry in door-local coordinates (0 = seam, doorW = outer edge).
    private val plateOuter = Path()
    private val plateInner = Path()
    private val armorTop = Path()
    private val armorBottom = Path()
    private val seamPlate = Path()
    private val outerEdge = Path()
    private val latchBlockTop = Path()
    private val latchBlockBottom = Path()
    private val groovePaths = ArrayList<Path>()
    private val ventPaths = ArrayList<Path>()
    private val boltPoints = ArrayList<Float>()
    private val traces = ArrayList<CircuitTrace>()
    private val pads = ArrayList<CircuitPad>()

    private data class CircuitTrace(
        val path: Path,
        val length: Float,
        val offset: Float,
        val startX: Float,
        val startY: Float,
        val endX: Float,
        val endY: Float,
        val index: Int,
    )

    private data class CircuitPad(val x: Float, val y: Float, val index: Int)

    init {
        isClickable = true
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!started && !finished && animator == null) startAnimation()
    }

    private fun startAnimation() {
        started = true
        try {
            val a = ValueAnimator.ofFloat(0f, TOTAL_MS.toFloat())
            a.duration = TOTAL_MS.toLong()
            a.interpolator = LinearInterpolator()
            a.addUpdateListener { anim ->
                if (!finished) {
                    elapsedMs = anim.animatedValue as Float
                    if (elapsedMs >= DOOR_OPEN_END && isClickable) isClickable = false
                    invalidate()
                }
            }
            a.addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (!finished) finishSplash()
                }
            })
            animator = a
            a.start()
        } catch (_: Throwable) {
            finishSplash()
        }
    }

    private fun finishSplash() {
        if (finished) return
        finished = true
        isClickable = false
        val a = animator
        animator = null
        try {
            a?.removeAllUpdateListeners()
            a?.removeAllListeners()
            a?.cancel()
        } catch (_: Throwable) {
        }
        val callback = onFinished
        onFinished = null
        if (isAttachedToWindow) {
            try {
                callback?.invoke()
            } catch (_: Throwable) {
            }
        }
    }

    override fun onDetachedFromWindow() {
        try {
            animator?.removeAllUpdateListeners()
            animator?.removeAllListeners()
            animator?.cancel()
        } catch (_: Throwable) {
        }
        animator = null
        onFinished = null
        logoBitmap?.let { if (!it.isRecycled) it.recycle() }
        logoBitmap = null
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        super.onSizeChanged(width, height, oldWidth, oldHeight)
        if (width <= 0 || height <= 0) return
        w = width.toFloat()
        h = height.toFloat()
        cx = w / 2f
        cy = h / 2f

        doorOverscan = 14f * dp
        doorW = cx + doorOverscan
        doorTravel = cx + 36f * dp
        lockR = min(h * 0.335f, w * 0.16f).coerceAtLeast(min(h * 0.25f, w * 0.12f))
        traceWidth = max(1.5f * dp, h * 0.0038f)

        wordWidth = buildWordmark(width.toInt(), height.toInt())
        buildDoorGeometry()
        buildBrushes()
        buildLogoBitmap()
    }

    private fun buildWordmark(width: Int, height: Int): Float {
        val textSize = min(height * 0.155f, width * 0.09f)
        wordPaint.textSize = textSize
        wordPaint.letterSpacing = 0.22f
        wordGlowPaint.textSize = textSize
        wordGlowPaint.letterSpacing = 0.22f
        wordSweepPaint.textSize = textSize
        wordSweepPaint.letterSpacing = 0.22f
        wordPaint.color = ORANGE
        wordGlowPaint.color = ORANGE
        wordSweepPaint.color = 0xFFFFE0C4.toInt()
        wordGlowPaint.setShadowLayer(textSize * 0.20f, 0f, 0f, withAlpha(ORANGE, 0.75f))
        return wordPaint.measureText(WORDMARK)
    }

    private fun buildBrushes() {
        doorGradient = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0xFF252A30.toInt(), 0xFF181B1F.toInt(), 0xFF0A0B0D.toInt()),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP,
        )
        haloPaint.shader = RadialGradient(
            0f, cy, lockR * 1.55f,
            intArrayOf(withAlpha(ORANGE, 0.55f), withAlpha(ORANGE, 0f)),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
    }

    private fun buildLogoBitmap() {
        logoBitmap?.let { if (!it.isRecycled) it.recycle() }
        logoBitmap = null
        try {
            val size = (lockR * 2.15f).toInt().coerceIn(192, 1024)
            val drawable = ContextCompat.getDrawable(context, R.drawable.ic_axonix_logo)?.mutate()
                ?: return
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setTint(Color.WHITE)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            logoBitmap = bmp
        } catch (_: Throwable) {
            logoBitmap = null
        }
    }

    private fun buildDoorGeometry() {
        plateOuter.reset()
        plateInner.reset()
        armorTop.reset()
        armorBottom.reset()
        seamPlate.reset()
        outerEdge.reset()
        latchBlockTop.reset()
        latchBlockBottom.reset()
        groovePaths.clear()
        ventPaths.clear()
        boltPoints.clear()
        traces.clear()
        pads.clear()

        val W = doorW
        val H = h
        val cut = min(W, H) * 0.035f

        addChamferedRect(plateOuter, 0.075f * W, 0.135f * H, 0.925f * W, 0.865f * H, cut)
        addChamferedRect(plateInner, 0.17f * W, 0.235f * H, 0.83f * W, 0.765f * H, cut * 0.75f)

        armorTop.addPath(polygon(
            0.045f * W, 0.045f * H,
            0.955f * W, 0.045f * H,
            0.985f * W, 0.13f * H,
            0.03f * W, 0.13f * H,
        ))
        armorBottom.addPath(polygon(
            0.03f * W, 0.87f * H,
            0.985f * W, 0.87f * H,
            0.955f * W, 0.955f * H,
            0.045f * W, 0.955f * H,
        ))
        seamPlate.addRect(0f, 0f, 0.06f * W, H, Path.Direction.CW)
        outerEdge.addRect(0.948f * W, 0f, W, H, Path.Direction.CW)
        addChamferedRect(latchBlockTop, 0f, 0.195f * H, 0.048f * W, 0.275f * H, cut * 0.4f)
        addChamferedRect(latchBlockBottom, 0f, 0.725f * H, 0.048f * W, 0.805f * H, cut * 0.4f)

        // Angular grooves and recessed seams.
        groovePaths.add(linePath(0.10f * W, 0.172f * H, 0.90f * W, 0.172f * H))
        groovePaths.add(linePath(0.10f * W, 0.828f * H, 0.90f * W, 0.828f * H))
        groovePaths.add(linePath(0.14f * W, 0.235f * H, 0.24f * W, 0.135f * H))
        groovePaths.add(linePath(0.76f * W, 0.865f * H, 0.86f * W, 0.765f * H))
        groovePaths.add(linePath(0.06f * W, 0.14f * H, 0.06f * W, 0.19f * H))
        groovePaths.add(linePath(0.06f * W, 0.81f * H, 0.06f * W, 0.86f * H))
        groovePaths.add(linePath(0.945f * W, 0.16f * H, 0.945f * W, 0.84f * H))

        // Recessed vent slots near the outer side.
        val ventW = 0.062f * W
        val ventH = 0.018f * H
        val ventX = 0.855f * W
        val ventR = ventH * 0.45f
        for (i in 0 until 3) {
            val top = (0.27f + i * 0.045f) * H
            addRoundRect(ventPaths, ventX, top, ventX + ventW, top + ventH, ventR)
            val bottomTop = (0.64f + i * 0.045f) * H
            addRoundRect(ventPaths, ventX, bottomTop, ventX + ventW, bottomTop + ventH, ventR)
        }

        // Bolts along the seam and the main armour plates.
        val boltXs = floatArrayOf(0.03f, 0.115f, 0.485f, 0.87f, 0.972f)
        val boltYs = floatArrayOf(0.10f, 0.21f, 0.79f, 0.90f)
        for (x in boltXs) {
            for (y in boltYs) {
                boltPoints.add(x * W)
                boltPoints.add(y * H)
            }
        }

        val rawTraces = listOf(
            floatArrayOf(0.08f, 0.24f, 0.23f, 0.24f, 0.30f, 0.31f, 0.30f, 0.40f, 0.39f, 0.49f),
            floatArrayOf(0.08f, 0.67f, 0.22f, 0.67f, 0.30f, 0.59f, 0.42f, 0.59f, 0.50f, 0.51f),
            floatArrayOf(0.40f, 0.19f, 0.54f, 0.19f, 0.62f, 0.27f, 0.78f, 0.27f, 0.84f, 0.33f),
            floatArrayOf(0.52f, 0.81f, 0.65f, 0.81f, 0.73f, 0.73f, 0.84f, 0.73f),
            floatArrayOf(0.13f, 0.43f, 0.23f, 0.43f, 0.28f, 0.48f, 0.28f, 0.55f, 0.22f, 0.61f),
            floatArrayOf(0.58f, 0.43f, 0.69f, 0.43f, 0.75f, 0.37f, 0.84f, 0.37f),
            floatArrayOf(0.58f, 0.57f, 0.69f, 0.57f, 0.75f, 0.63f, 0.84f, 0.63f),
            floatArrayOf(0.36f, 0.36f, 0.36f, 0.30f, 0.42f, 0.24f, 0.50f, 0.24f),
            floatArrayOf(0.62f, 0.36f, 0.62f, 0.31f, 0.68f, 0.25f),
        )
        var traceIndex = 0
        for (raw in rawTraces) {
            val path = Path()
            path.moveTo(raw[0] * W, raw[1] * H)
            var i = 2
            while (i < raw.size) {
                path.lineTo(raw[i] * W, raw[i + 1] * H)
                i += 2
            }
            pathMeasure.setPath(path, false)
            val length = pathMeasure.length
            val startX = raw[0] * W
            val startY = raw[1] * H
            val endX = raw[raw.size - 2] * W
            val endY = raw[raw.size - 1] * H
            traces.add(
                CircuitTrace(
                    path = path,
                    length = length,
                    offset = (traceIndex * 0.173f) % 1f,
                    startX = startX,
                    startY = startY,
                    endX = endX,
                    endY = endY,
                    index = traceIndex,
                ),
            )
            pads.add(CircuitPad(startX, startY, traceIndex))
            pads.add(CircuitPad(endX, endY, traceIndex))
            // Small pads at key elbows.
            if (raw.size >= 8) {
                pads.add(CircuitPad(raw[raw.size - 6] * W, raw[raw.size - 5] * H, traceIndex))
            }
            traceIndex++
        }
    }

    private fun addRoundRect(target: ArrayList<Path>, left: Float, top: Float, right: Float, bottom: Float, radius: Float) {
        val p = Path()
        tempRect.set(left, top, right, bottom)
        p.addRoundRect(tempRect, radius, radius, Path.Direction.CW)
        target.add(p)
    }

    private fun linePath(x1: Float, y1: Float, x2: Float, y2: Float): Path {
        return Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        }
    }

    private fun polygon(vararg pts: Float): Path {
        return Path().apply {
            moveTo(pts[0], pts[1])
            var i = 2
            while (i < pts.size) {
                lineTo(pts[i], pts[i + 1])
                i += 2
            }
            close()
        }
    }

    private fun addChamferedRect(path: Path, left: Float, top: Float, right: Float, bottom: Float, cut: Float) {
        path.reset()
        path.moveTo(left + cut, top)
        path.lineTo(right - cut, top)
        path.lineTo(right, top + cut)
        path.lineTo(right, bottom - cut)
        path.lineTo(right - cut, bottom)
        path.lineTo(left + cut, bottom)
        path.lineTo(left, bottom - cut)
        path.lineTo(left, top + cut)
        path.close()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (w <= 0f || h <= 0f) return
        try {
            drawScene(canvas)
        } catch (_: Throwable) {
            // Never leave a broken black overlay on top of the dashboard.
            post { finishSplash() }
        }
    }

    private fun drawScene(canvas: Canvas) {
        val t = elapsedMs

        val wordP = easeOutCubic(clamp01((t - WORDMARK_START) / WORDMARK_DURATION))
        val closeP = clamp01((t - DOOR_CLOSE_START) / DOOR_CLOSE_DURATION)
        val closeE = easeInOutCubic(closeP)
        val lockP = clamp01((t - LOCK_START) / LOCK_DURATION)
        val lockE = easeOutBack(lockP)
        val energyP = easeOutCubic(clamp01((t - ENERGY_START) / ENERGY_DURATION))
        val openP = clamp01((t - DOOR_OPEN_START) / DOOR_OPEN_DURATION)
        val openE = easeInOutCubic(openP)

        val dx = when {
            t < DOOR_CLOSE_START -> doorTravel
            t < DOOR_CLOSE_END -> doorTravel * (1f - closeE)
            t < DOOR_OPEN_START -> 0f
            t < DOOR_OPEN_END -> doorTravel * openE
            else -> doorTravel
        }

        // Black hides the dashboard until the doors are fully shut. After that the doors
        // cover the whole screen, so the opening gap shows the live dashboard directly.
        if (t < DOOR_OPEN_START) {
            canvas.drawColor(Color.BLACK)
        }

        // Brief cinematic impact shake right after the energy activation.
        var shakeX = 0f
        var shakeY = 0f
        if (t >= SHAKE_START && t < SHAKE_END) {
            val sp = (t - SHAKE_START) / SHAKE_DURATION
            val amp = min(w, h) * 0.008f * (1f - sp) * (1f - sp)
            shakeX = sin(sp * PI * 6.0).toFloat() * amp
            shakeY = cos(sp * PI * 8.0).toFloat() * amp * 0.55f
        }

        canvas.save()
        if (shakeX != 0f || shakeY != 0f) canvas.translate(shakeX, shakeY)

        // Scene 02: wordmark reveal.
        if (t >= WORDMARK_START && t < DOOR_CLOSE_END && wordP > 0f) {
            drawWordmark(canvas, t, wordP)
        }

        val lockAlpha = when {
            t < DOOR_CLOSE_START -> 0f
            t < DOOR_CLOSE_END -> clamp01((closeE - 0.55f) / 0.34f)
            else -> 1f
        }

        val circuitDraw = when {
            t < DOOR_CLOSE_START -> 0f
            t < DOOR_CLOSE_END -> clamp01((closeP - 0.04f) / 0.72f)
            else -> 1f
        }

        val leftSeam = cx - dx
        val rightSeam = cx + dx
        val showDoors = t >= DOOR_CLOSE_START
        if (showDoors) {
            drawDoor(
                canvas = canvas,
                left = true,
                seamX = leftSeam,
                t = t,
                lockP = lockE,
                energyP = energyP,
                lockAlpha = lockAlpha,
                circuitDraw = circuitDraw,
            )
            drawDoor(
                canvas = canvas,
                left = false,
                seamX = rightSeam,
                t = t,
                lockP = lockE,
                energyP = energyP,
                lockAlpha = lockAlpha,
                circuitDraw = circuitDraw,
            )
        }

        // Expanding energy pulse from the central mechanism.
        if (t >= ENERGY_START && t < ENERGY_END) {
            val pulseP = clamp01((t - ENERGY_START) / ENERGY_DURATION)
            val radius = lockR * (0.42f + pulseP * 1.06f)
            glowPaint.color = ORANGE
            glowPaint.alpha = ((1f - pulseP).pow(2) * 0.55f * 255f).toInt().coerceIn(0, 255)
            glowPaint.strokeWidth = max(1.5f * dp, lockR * 0.035f * (1f - pulseP * 0.65f))
            canvas.drawCircle(cx, cy, radius, glowPaint)
        }

        canvas.restore()
    }

    private fun drawWordmark(canvas: Canvas, t: Float, wordP: Float) {
        val baseline = cy - (wordPaint.ascent() + wordPaint.descent()) / 2f

        wordGlowPaint.alpha = (wordP * 0.72f * 255f).toInt().coerceIn(0, 255)
        canvas.drawText(WORDMARK, cx, baseline, wordGlowPaint)

        wordPaint.alpha = (wordP * 255f).toInt().coerceIn(0, 255)
        canvas.drawText(WORDMARK, cx, baseline, wordPaint)

        // Horizontal energy sweep during the reveal.
        if (t >= WORDMARK_START + 120f && t <= WORDMARK_START + WORDMARK_DURATION) {
            val sweepP = clamp01((t - (WORDMARK_START + 120f)) / 330f)
            if (sweepP in 0f..1f) {
                val sweepX = cx - wordWidth * 0.68f + wordWidth * 1.36f * sweepP
                val halfBand = max(wordWidth * 0.09f, 18f * dp)
                val textHeight = wordPaint.textSize * 1.3f
                canvas.save()
                canvas.clipRect(sweepX - halfBand, baseline - textHeight, sweepX + halfBand, baseline + textHeight * 0.5f)
                wordSweepPaint.alpha = (sin(sweepP * PI).toFloat() * wordP * 0.55f * 255f).toInt().coerceIn(0, 255)
                canvas.drawText(WORDMARK, cx, baseline, wordSweepPaint)
                canvas.restore()
            }
        }
    }

    private fun drawDoor(
        canvas: Canvas,
        left: Boolean,
        seamX: Float,
        t: Float,
        lockP: Float,
        energyP: Float,
        lockAlpha: Float,
        circuitDraw: Float,
    ) {
        canvas.save()
        canvas.translate(seamX, 0f)
        if (left) canvas.scale(-1f, 1f)

        // Base metal.
        basePaint.shader = doorGradient
        basePaint.alpha = 255
        canvas.drawRect(0f, 0f, doorW, h, basePaint)
        basePaint.shader = null

        // Hard metallic edges of the door.
        setPaint(fillPaint, 0xFF171A1D.toInt(), 1f)
        canvas.drawRect(0f, 0f, doorW, h, fillPaint)

        // Base gradient on top.
        basePaint.shader = doorGradient
        basePaint.alpha = 255
        canvas.drawRect(0.015f * doorW, 0.015f * h, doorW - 0.01f * doorW, h - 0.015f * h, basePaint)
        basePaint.shader = null

        // Top and bottom armour bands.
        drawPlate(canvas, armorTop, 0xFF20252A.toInt(), 0xFF3A4046.toInt(), max(1f, 1.3f * dp))
        drawPlate(canvas, armorBottom, 0xFF1A1E22.toInt(), 0xFF343A40.toInt(), max(1f, 1.3f * dp))

        // Layered main plates.
        drawPlate(canvas, plateOuter, 0xFF171B1F.toInt(), 0xFF343434.toInt(), max(1.2f, 1.8f * dp))
        drawPlate(canvas, plateInner, 0xFF0E1114.toInt(), 0xFF2A2F34.toInt(), max(1.1f, 1.6f * dp))

        // Seam strip and outer edge band.
        setPaint(fillPaint, 0xFF252A2F.toInt(), 1f)
        canvas.drawRect(0f, 0f, 0.06f * doorW, h, fillPaint)
        setPaint(fillPaint, 0xFF181B1F.toInt(), 1f)
        canvas.drawRect(0.948f * doorW, 0f, doorW, h, fillPaint)

        // Highlight lines on metallic edges.
        setPaint(linePaint, 0xFF7E858C.toInt(), 0.32f)
        linePaint.strokeWidth = max(1f, 1.1f * dp)
        canvas.drawLine(0.06f * doorW, 0f, 0.06f * doorW, h, linePaint)
        canvas.drawLine(0.948f * doorW, 0f, 0.948f * doorW, h, linePaint)
        setPaint(linePaint, 0xFFAEB4BA.toInt(), 0.18f)
        canvas.drawLine(0.02f * doorW, 0.01f * h, 0.02f * doorW, 0.99f * h, linePaint)

        // Seam latch blocks.
        drawPlate(canvas, latchBlockTop, 0xFF2C3238.toInt(), 0xFF5C636A.toInt(), max(1f, 1.2f * dp))
        drawPlate(canvas, latchBlockBottom, 0xFF2C3238.toInt(), 0xFF5C636A.toInt(), max(1f, 1.2f * dp))

        // Grooves.
        setPaint(linePaint, 0xFF050607.toInt(), 0.85f)
        linePaint.strokeWidth = max(1.2f * dp, 2.2f * dp)
        for (p in groovePaths) canvas.drawPath(p, linePaint)
        setPaint(linePaint, 0xFF525A62.toInt(), 0.22f)
        linePaint.strokeWidth = max(0.8f * dp, 1f * dp)
        for (p in groovePaths) canvas.drawPath(p, linePaint)

        // Recessed vent slots.
        setPaint(fillPaint, 0xFF050607.toInt(), 0.9f)
        for (p in ventPaths) canvas.drawPath(p, fillPaint)
        setPaint(linePaint, 0xFF3F464D.toInt(), 0.55f)
        linePaint.strokeWidth = max(0.8f * dp, 1f * dp)
        for (p in ventPaths) canvas.drawPath(p, linePaint)

        // Bolts.
        val boltRadius = max(1.7f * dp, h * 0.0045f)
        var bi = 0
        while (bi + 1 < boltPoints.size) {
            val bx = boltPoints[bi]
            val by = boltPoints[bi + 1]
            setPaint(fillPaint, 0xFF15181B.toInt(), 1f)
            canvas.drawCircle(bx, by, boltRadius, fillPaint)
            setPaint(linePaint, 0xFF737A82.toInt(), 0.65f)
            linePaint.strokeWidth = max(0.8f * dp, 1f * dp)
            canvas.drawCircle(bx, by, boltRadius, linePaint)
            setPaint(fillPaint, 0xFF50575E.toInt(), 0.7f)
            canvas.drawCircle(bx - boltRadius * 0.25f, by - boltRadius * 0.25f, boltRadius * 0.28f, fillPaint)
            bi += 2
        }

        // Integrated circuit patterns.
        drawCircuits(canvas, t, energyP, circuitDraw)

        // The central lock is split by the seam. Each door carries its own half.
        if (lockAlpha > 0.001f) {
            canvas.save()
            canvas.clipRect(0f, 0f, doorW, h)
            drawLockHalf(canvas, lockP, energyP, lockAlpha)
            canvas.restore()
        }

        canvas.restore()
    }

    private fun drawCircuits(canvas: Canvas, t: Float, energyP: Float, circuitDraw: Float) {
        if (circuitDraw <= 0.001f) return
        for (trace in traces) {
            pathMeasure.setPath(trace.path, false)
            val len = trace.length
            if (len <= 0f) continue

            val visibleLen = len * circuitDraw
            val delay = (trace.index % 5) * 0.045f
            val localEnergy = clamp01((energyP - delay) / 0.82f)
            val orangeLen = len * localEnergy

            // Carved channel under the trace.
            setSegment(0f, visibleLen)
            if (!segmentPath.isEmpty) {
                setPaint(tracePaint, 0xFF050607.toInt(), 0.6f)
                tracePaint.strokeWidth = traceWidth * 2.6f
                canvas.drawPath(segmentPath, tracePaint)
            }

            // Inactive gray trace.
            if (!segmentPath.isEmpty) {
                setPaint(tracePaint, GRAY, 0.88f)
                tracePaint.strokeWidth = traceWidth
                canvas.drawPath(segmentPath, tracePaint)
            }

            // Subtle directional light movement while the doors are closing.
            if (t < DOOR_CLOSE_END) {
                val travel = clamp01((t - DOOR_CLOSE_START) / DOOR_CLOSE_DURATION)
                val pulsePos = (travel * 1.35f + trace.offset) % 1f
                if (pulsePos <= circuitDraw) {
                    val pulseStart = max(0f, pulsePos - 0.035f) * len
                    val pulseEnd = min(circuitDraw, pulsePos + 0.035f) * len
                    if (pulseEnd > pulseStart) {
                        setSegment(pulseStart, pulseEnd)
                        if (!segmentPath.isEmpty) {
                            setPaint(tracePaint, 0xFFE5E5E5.toInt(), 0.45f)
                            tracePaint.strokeWidth = traceWidth * 1.35f
                            canvas.drawPath(segmentPath, tracePaint)
                        }
                    }
                }
            }

            // Orange energy illumination.
            if (localEnergy > 0.001f && orangeLen > 0.001f) {
                setSegment(0f, orangeLen)
                if (!segmentPath.isEmpty) {
                    setPaint(tracePaint, ORANGE, 0.16f * localEnergy)
                    tracePaint.strokeWidth = traceWidth * 3.4f
                    canvas.drawPath(segmentPath, tracePaint)

                    setPaint(tracePaint, ORANGE, 0.98f)
                    tracePaint.strokeWidth = traceWidth
                    canvas.drawPath(segmentPath, tracePaint)
                }

                // Travelling bright spark inside the active trace.
                val sparkPos = (((t - ENERGY_START) / 1150f) + trace.offset) % 1f
                if (sparkPos <= localEnergy) {
                    val sparkStart = max(0f, sparkPos - 0.05f) * len
                    val sparkEnd = min(localEnergy, sparkPos + 0.05f) * len
                    if (sparkEnd > sparkStart) {
                        setSegment(sparkStart, sparkEnd)
                        if (!segmentPath.isEmpty) {
                            setPaint(tracePaint, 0xFFFFD9B8.toInt(), 0.72f * localEnergy)
                            tracePaint.strokeWidth = traceWidth * 1.25f
                            canvas.drawPath(segmentPath, tracePaint)
                        }
                    }
                }
            }
        }

        // Pads at trace ends and elbows.
        val padFade = clamp01((circuitDraw - 0.55f) / 0.35f)
        if (padFade > 0f) {
            val baseRadius = traceWidth * 1.75f
            for (pad in pads) {
                setPaint(fillPaint, GRAY, 0.88f * padFade)
                canvas.drawCircle(pad.x, pad.y, baseRadius, fillPaint)
                setPaint(fillPaint, 0xFF0B0D0F.toInt(), 0.9f * padFade)
                canvas.drawCircle(pad.x, pad.y, baseRadius * 0.45f, fillPaint)
                val delay = (pad.index % 5) * 0.045f
                val localEnergy = clamp01((energyP - delay) / 0.82f)
                if (localEnergy > 0.001f) {
                    setPaint(fillPaint, ORANGE, 0.2f * localEnergy)
                    canvas.drawCircle(pad.x, pad.y, baseRadius * 2.0f, fillPaint)
                    setPaint(fillPaint, ORANGE, localEnergy)
                    canvas.drawCircle(pad.x, pad.y, baseRadius, fillPaint)
                }
            }
        }
    }

    private fun setSegment(start: Float, end: Float) {
        segmentPath.reset()
        if (end > start) {
            pathMeasure.getSegment(start, end, segmentPath, true)
        }
    }

    private fun drawLockHalf(canvas: Canvas, lockP: Float, energyP: Float, alpha: Float) {
        val a = alpha.coerceIn(0f, 1f)
        val R = lockR
        val lx = 0f
        val ly = cy

        // Warm halo behind the mechanism.
        if (energyP > 0.001f) {
            haloPaint.alpha = (energyP * a * 255f).toInt().coerceIn(0, 255)
            canvas.drawCircle(lx, ly, R * 1.55f, haloPaint)
        }

        // Outer base disc.
        setPaint(fillPaint, 0xFF0C0E10.toInt(), a)
        canvas.drawCircle(lx, ly, R, fillPaint)

        // Outer metallic ring.
        setPaint(linePaint, GUNMETAL, a)
        linePaint.strokeWidth = R * 0.12f
        canvas.drawCircle(lx, ly, R * 0.94f, linePaint)
        setPaint(linePaint, 0xFF7A8188.toInt(), 0.32f * a)
        linePaint.strokeWidth = R * 0.022f
        ovalRect.set(lx - R * 0.94f, ly - R * 0.94f, lx + R * 0.94f, ly + R * 0.94f)
        canvas.drawArc(ovalRect, -155f, 100f, false, linePaint)
        setPaint(linePaint, 0xFF050607.toInt(), 0.55f * a)
        linePaint.strokeWidth = R * 0.03f
        canvas.drawArc(ovalRect, 25f, 100f, false, linePaint)

        // Rotating outer locking assembly.
        canvas.save()
        canvas.rotate(-9f * lockP, lx, ly)

        ovalRect.set(lx - R * 0.79f, ly - R * 0.79f, lx + R * 0.79f, ly + R * 0.79f)
        for (i in 0 until 12) {
            val start = i * 30f + 2f
            val sweep = 22f + 3.2f * lockP.coerceIn(0f, 1f)
            setPaint(
                linePaint,
                if (i % 2 == 0) 0xFF3B4046.toInt() else 0xFF292D31.toInt(),
                a,
            )
            linePaint.strokeWidth = R * 0.087f
            canvas.drawArc(ovalRect, start, sweep, false, linePaint)
        }

        // Segment dividers, locking notches and bolts.
        for (i in 0 until 12) {
            val angle = (i * 30f + 15f) * PI / 180.0
            val ca = cos(angle).toFloat()
            val sa = sin(angle).toFloat()
            setPaint(linePaint, 0xFF101214.toInt(), 0.85f * a)
            linePaint.strokeWidth = R * 0.026f
            canvas.drawLine(
                lx + ca * R * 0.65f,
                ly + sa * R * 0.65f,
                lx + ca * R * 0.87f,
                ly + sa * R * 0.87f,
                linePaint,
            )
            val bx = lx + ca * R * 0.79f
            val by = ly + sa * R * 0.79f
            setPaint(fillPaint, 0xFF131619.toInt(), a)
            canvas.drawCircle(bx, by, R * 0.032f, fillPaint)
            setPaint(linePaint, 0xFF747B82.toInt(), 0.55f * a)
            linePaint.strokeWidth = R * 0.011f
            canvas.drawCircle(bx, by, R * 0.032f, linePaint)
        }

        // Four heavier locking pawls that seat inward as the lock engages.
        for (i in 0 until 4) {
            canvas.save()
            canvas.rotate(i * 90f + 45f, lx, ly)
            val inward = R * 0.035f * (1f - lockP.coerceIn(0f, 1f))
            tempRect.set(
                lx - R * 0.052f,
                ly - R * 0.735f + inward,
                lx + R * 0.052f,
                ly - R * 0.63f + inward,
            )
            setPaint(fillPaint, 0xFF22272C.toInt(), a)
            canvas.drawRoundRect(tempRect, R * 0.018f, R * 0.018f, fillPaint)
            setPaint(linePaint, 0xFF6C737A.toInt(), 0.45f * a)
            linePaint.strokeWidth = max(0.8f, R * 0.009f)
            canvas.drawRoundRect(tempRect, R * 0.018f, R * 0.018f, linePaint)
            canvas.restore()
        }
        canvas.restore()

        // Inner recessed housing.
        setPaint(fillPaint, 0xFF07090B.toInt(), a)
        canvas.drawCircle(lx, ly, R * 0.67f, fillPaint)

        // Static mechanical guide ring.
        setPaint(linePaint, 0xFF2B2F34.toInt(), a)
        linePaint.strokeWidth = R * 0.045f
        canvas.drawCircle(lx, ly, R * 0.63f, linePaint)
        setPaint(linePaint, 0xFF60676E.toInt(), 0.26f * a)
        linePaint.strokeWidth = R * 0.012f
        canvas.drawCircle(lx, ly, R * 0.63f, linePaint)

        // Fine tick marks around the inner ring.
        for (i in 0 until 32) {
            val angle = (i * 11.25f - 90f) * PI / 180.0
            val ca = cos(angle).toFloat()
            val sa = sin(angle).toFloat()
            val inner = if (i % 4 == 0) R * 0.60f else R * 0.615f
            setPaint(linePaint, 0xFF565C62.toInt(), 0.55f * a)
            linePaint.strokeWidth = max(0.7f, R * (if (i % 4 == 0) 0.009f else 0.005f))
            canvas.drawLine(
                lx + ca * inner,
                ly + sa * inner,
                lx + ca * R * 0.638f,
                ly + sa * R * 0.638f,
                linePaint,
            )
        }

        // Inner active ring: gray until the doors are sealed, then orange energy.
        val ringRadius = R * 0.555f
        setPaint(linePaint, GRAY, a)
        linePaint.strokeWidth = R * 0.044f
        canvas.drawCircle(lx, ly, ringRadius, linePaint)

        if (energyP > 0.001f) {
            ovalRect.set(lx - ringRadius, ly - ringRadius, lx + ringRadius, ly + ringRadius)
            // Layered orange glow.
            setPaint(linePaint, ORANGE, 0.10f * energyP * a)
            linePaint.strokeWidth = R * 0.17f
            canvas.drawCircle(lx, ly, ringRadius, linePaint)
            setPaint(linePaint, ORANGE, 0.20f * energyP * a)
            linePaint.strokeWidth = R * 0.095f
            canvas.drawCircle(lx, ly, ringRadius, linePaint)
            setPaint(linePaint, ORANGE, 0.96f * energyP * a)
            linePaint.strokeWidth = R * 0.044f
            canvas.drawArc(ovalRect, -90f, 360f * energyP, false, linePaint)
            // Bright leading edge.
            setPaint(linePaint, 0xFFFFD5AD.toInt(), 0.82f * energyP * a)
            linePaint.strokeWidth = R * 0.016f
            canvas.drawArc(ovalRect, -90f + 360f * energyP - 34f, 34f, false, linePaint)
        }

        // Central AXONIX emblem, rendered from the same master vector drawable as the launcher.
        val bmp = logoBitmap
        if (bmp != null && !bmp.isRecycled) {
            val destHalf = R * 1.025f
            drawableDest.set(lx - destHalf, ly - destHalf, lx + destHalf, ly + destHalf)

            if (energyP > 0.001f) {
                // Soft bloom made from scaled copies of the same emblem.
                logoPaint.colorFilter = PorterDuffColorFilter(ORANGE, PorterDuff.Mode.SRC_IN)
                logoPaint.alpha = (0.16f * energyP * a * 255f).toInt().coerceIn(0, 255)
                val bloom1 = destHalf * 1.10f
                drawableDest.set(lx - bloom1, ly - bloom1, lx + bloom1, ly + bloom1)
                canvas.drawBitmap(bmp, null, drawableDest, logoPaint)

                logoPaint.alpha = (0.09f * energyP * a * 255f).toInt().coerceIn(0, 255)
                val bloom2 = destHalf * 1.21f
                drawableDest.set(lx - bloom2, ly - bloom2, lx + bloom2, ly + bloom2)
                canvas.drawBitmap(bmp, null, drawableDest, logoPaint)

                drawableDest.set(lx - destHalf, ly - destHalf, lx + destHalf, ly + destHalf)
            }

            val logoColor = blendColor(GRAY, ORANGE, energyP)
            logoPaint.colorFilter = PorterDuffColorFilter(logoColor, PorterDuff.Mode.SRC_IN)
            logoPaint.alpha = (a * 255f).toInt().coerceIn(0, 255)
            canvas.drawBitmap(bmp, null, drawableDest, logoPaint)
        }
    }

    private fun drawPlate(canvas: Canvas, path: Path, fill: Int, stroke: Int, strokeWidth: Float) {
        setPaint(fillPaint, fill, 1f)
        canvas.drawPath(path, fillPaint)
        setPaint(linePaint, stroke, 1f)
        linePaint.strokeWidth = strokeWidth
        canvas.drawPath(path, linePaint)
    }

    private fun setPaint(paint: Paint, color: Int, alpha: Float = 1f) {
        paint.color = color
        val base = Color.alpha(color) / 255f
        paint.alpha = (base * alpha.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
    }

    private fun withAlpha(color: Int, alpha: Float): Int {
        return Color.argb(
            (alpha.coerceIn(0f, 1f) * 255f).toInt(),
            Color.red(color),
            Color.green(color),
            Color.blue(color),
        )
    }

    private fun blendColor(from: Int, to: Int, amount: Float): Int {
        val t = clamp01(amount)
        return Color.argb(
            (Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * t).toInt(),
            (Color.red(from) + (Color.red(to) - Color.red(from)) * t).toInt(),
            (Color.green(from) + (Color.green(to) - Color.green(from)) * t).toInt(),
            (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t).toInt(),
        )
    }

    private fun clamp01(v: Float): Float = v.coerceIn(0f, 1f)

    private fun easeOutCubic(t: Float): Float {
        val x = 1f - clamp01(t)
        return 1f - x * x * x
    }

    private fun easeInOutCubic(t: Float): Float {
        val x = clamp01(t)
        return if (x < 0.5f) {
            4f * x * x * x
        } else {
            1f - (-2f * x + 2f).pow(3) / 2f
        }
    }

    private fun easeOutBack(t: Float): Float {
        val x = clamp01(t)
        val c1 = 1.15f
        val c3 = c1 + 1f
        val p = x - 1f
        return 1f + c3 * p * p * p + c1 * p * p
    }

    companion object {
        private const val ORANGE = 0xFFC85305.toInt()
        private const val GRAY = 0xFF858585.toInt()
        private const val GUNMETAL = 0xFF343434.toInt()
        private const val WORDMARK = "AXONIX"

        // Scene timings in milliseconds.
        private const val WORDMARK_START = 250f
        private const val WORDMARK_DURATION = 650f
        private const val DOOR_CLOSE_START = 900f
        private const val DOOR_CLOSE_DURATION = 900f
        private const val DOOR_CLOSE_END = DOOR_CLOSE_START + DOOR_CLOSE_DURATION
        private const val LOCK_START = DOOR_CLOSE_END
        private const val LOCK_DURATION = 450f
        private const val ENERGY_START = LOCK_START + LOCK_DURATION
        private const val ENERGY_DURATION = 450f
        private const val ENERGY_END = ENERGY_START + ENERGY_DURATION
        private const val SHAKE_START = ENERGY_END
        private const val SHAKE_DURATION = 150f
        private const val SHAKE_END = SHAKE_START + SHAKE_DURATION
        private const val DOOR_OPEN_START = SHAKE_END
        private const val DOOR_OPEN_DURATION = 1100f
        private const val DOOR_OPEN_END = DOOR_OPEN_START + DOOR_OPEN_DURATION
        private const val TOTAL_MS = 4300f
    }
}
