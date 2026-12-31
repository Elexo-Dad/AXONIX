package com.axonix.app.service

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.axonix.app.R
import kotlin.math.min

/** AXONIX feature panel palette (black, orange and silver identity). */
internal object OverlayPalette {
    const val ORANGE = 0xFFD05606.toInt()
    const val ORANGE_DARK = 0xFFC85305.toInt()
    const val SURFACE = 0xFF1A1A1A.toInt()
    const val ELEVATED = 0xFF222222.toInt()
    const val TEXT_PRIMARY = 0xFFFFFFFF.toInt()
    const val TEXT_SECONDARY = 0xFFCCCCCC.toInt()
    const val SILVER = 0xFFBFC3C8.toInt()
    const val SILVER_BORDER = 0xFF73777C.toInt()
}

/** One entry of the in-game feature panel. Keys match [com.axonix.app.ui.ToolFeature]. */
data class OverlayFeature(val key: String, val label: String, val iconRes: Int)

/**
 * The exact seven AXONIX features shown in the in-game panel.
 * Order defines the two-column grid:
 * Macro | GFX Tool, Crosshair | Sensitivity, FPS Meter | Record, FPS Boost.
 */
val OVERLAY_FEATURES: List<OverlayFeature> = listOf(
    OverlayFeature("macro", "Macro", R.drawable.ic_feature_macro),
    OverlayFeature("gfx_tool", "GFX Tool", R.drawable.ic_feature_gfx),
    OverlayFeature("crosshair", "Crosshair", R.drawable.ic_feature_crosshair),
    OverlayFeature("sensitivity", "Sensitivity", R.drawable.ic_feature_sensitivity),
    OverlayFeature("fps_meter", "FPS Meter", R.drawable.ic_feature_fps),
    OverlayFeature("record", "Record", R.drawable.ic_feature_record),
    OverlayFeature("fps_boost", "FPS Boost", R.drawable.ic_feature_boost),
)

/**
 * Left side drawer shown over the game.
 *
 * The window is focusable and touch modal while it is open:
 * - A touch outside the panel is delivered as ACTION_OUTSIDE and closes the panel. The game
 *   does not receive that touch.
 * - Android Back closes the panel.
 * - Touches inside the panel are handled by the feature tiles and never close the panel.
 */
class OverlayPanelView(
    context: Context,
    private val onFeatureSelected: (String) -> Unit,
    private val onDismiss: () -> Unit,
) : FrameLayout(context) {

    private val density = resources.displayMetrics.density

    init {
        background = PanelBackgroundDrawable(context)
        isFocusable = true
        isFocusableInTouchMode = true
        buildContent()
    }

    private fun dp(value: Int): Int = (value * density + 0.5f).toInt()

    private fun buildContent() {
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(14), dp(26), dp(14))
        }
        addView(content, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        // Header: AXONIX emblem and title.
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = ImageView(context).apply {
            setImageResource(R.drawable.ic_axonix_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(30), dp(30)))

        val titleColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, 0, 0)
        }
        titleColumn.addView(TextView(context).apply {
            text = "AXONIX"
            setTextColor(OverlayPalette.TEXT_PRIMARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            letterSpacing = 0.12f
            isSingleLine = true
        })
        titleColumn.addView(TextView(context).apply {
            text = "GAME TOOLS"
            setTextColor(OverlayPalette.ORANGE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            letterSpacing = 0.22f
            isSingleLine = true
        })
        header.addView(titleColumn, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        content.addView(header, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        // Orange illuminated divider.
        val divider = View(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(OverlayPalette.ORANGE, 0x99D05606.toInt(), 0x00D05606),
            ).apply { cornerRadius = dp(1).toFloat() }
        }
        content.addView(
            divider,
            LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(1)).apply {
                topMargin = dp(9)
                bottomMargin = dp(9)
            },
        )

        // Two-column grid. Seven items: four rows, the last row holds FPS Boost only.
        val grid = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        OVERLAY_FEATURES.chunked(2).forEachIndexed { rowIndex, rowItems ->
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            rowItems.forEachIndexed { columnIndex, feature ->
                val tileParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                if (columnIndex == 1) tileParams.marginStart = dp(10)
                row.addView(buildTile(feature), tileParams)
            }
            if (rowItems.size == 1) {
                // Empty slot keeps the single last item at the same width as every other tile.
                val spacer = View(context)
                val spacerParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                spacerParams.marginStart = dp(10)
                row.addView(spacer, spacerParams)
            }
            val rowParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
            if (rowIndex > 0) rowParams.topMargin = dp(8)
            grid.addView(row, rowParams)
        }
        content.addView(grid, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
    }

    private fun buildTile(feature: OverlayFeature): View {
        val tile = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = false
            contentDescription = feature.label
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }

        // Selector background (pressed orange border) wrapped in a subtle orange ripple.
        val selector = ContextCompat.getDrawable(context, R.drawable.feature_tile_bg)
        val mask = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(14).toFloat()
        }
        tile.background = RippleDrawable(
            ColorStateList.valueOf(0x40D05606),
            selector,
            mask,
        )

        val icon = ImageView(context).apply {
            setImageResource(feature.iconRes)
            setColorFilter(OverlayPalette.ORANGE, PorterDuff.Mode.SRC_IN)
        }
        tile.addView(icon, LinearLayout.LayoutParams(dp(24), dp(24)))

        val label = TextView(context).apply {
            text = feature.label
            setTextColor(OverlayPalette.TEXT_PRIMARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            isSingleLine = true
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER
        }
        tile.addView(
            label,
            LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(4)
            },
        )

        // Lightweight press feedback: small scale press and release.
        tile.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> view.animate()
                    .scaleX(0.95f).scaleY(0.95f).setDuration(80L).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> view.animate()
                    .scaleX(1f).scaleY(1f).setDuration(110L).start()
            }
            false
        }
        tile.setOnClickListener { onFeatureSelected(feature.key) }
        return tile
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            onDismiss()
            return true
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE) {
            if (event.action == KeyEvent.ACTION_UP) onDismiss()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // Keep the game in fullscreen while the focusable panel window is open.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowInsetsController?.let { controller ->
                controller.hide(WindowInsets.Type.systemBars())
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                )
        }
        requestFocus()
    }
}

/**
 * Panel background: dark translucent vertical gradient with a rounded right boundary,
 * subtle silver outline and an orange accent light along the outer curve.
 */
private class PanelBackgroundDrawable(context: Context) : Drawable() {

    private val density = context.resources.displayMetrics.density
    private val corner = 36f * density
    private val path = Path()
    private val boundsRect = RectF()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
        color = OverlayPalette.SILVER_BORDER
    }
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
        strokeCap = Paint.Cap.ROUND
    }

    override fun onBoundsChange(bounds: Rect) {
        val inset = 0.5f * density
        boundsRect.set(
            bounds.left.toFloat() + inset,
            bounds.top.toFloat() + inset,
            bounds.right.toFloat() - inset,
            bounds.bottom.toFloat() - inset,
        )
        val radius = min(corner, boundsRect.height() / 2f)
        path.reset()
        path.addRoundRect(
            boundsRect,
            floatArrayOf(0f, 0f, radius, radius, radius, radius, 0f, 0f),
            Path.Direction.CW,
        )
        fillPaint.shader = LinearGradient(
            boundsRect.left,
            boundsRect.top,
            boundsRect.right,
            boundsRect.bottom,
            intArrayOf(0xFF1C1C1C.toInt(), 0xFF111111.toInt(), 0xFF080808.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        val accentX = boundsRect.right - 5f * density
        val accentStartY = boundsRect.top + boundsRect.height() * 0.16f
        val accentEndY = boundsRect.bottom - boundsRect.height() * 0.16f
        accentPaint.shader = LinearGradient(
            accentX,
            accentStartY,
            accentX,
            accentEndY,
            intArrayOf(0x00D05606, OverlayPalette.ORANGE, OverlayPalette.ORANGE, 0x00D05606),
            floatArrayOf(0f, 0.14f, 0.86f, 1f),
            Shader.TileMode.CLAMP,
        )
    }

    override fun draw(canvas: Canvas) {
        canvas.drawPath(path, fillPaint)
        canvas.drawPath(path, strokePaint)
        val accentX = boundsRect.right - 5f * density
        if (boundsRect.height() > 0f) {
            canvas.drawLine(
                accentX,
                boundsRect.top + boundsRect.height() * 0.16f,
                accentX,
                boundsRect.bottom - boundsRect.height() * 0.16f,
                accentPaint,
            )
        }
    }

    override fun setAlpha(alpha: Int) {
        fillPaint.alpha = alpha
        strokePaint.alpha = alpha
        accentPaint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fillPaint.colorFilter = colorFilter
        strokePaint.colorFilter = colorFilter
        accentPaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
