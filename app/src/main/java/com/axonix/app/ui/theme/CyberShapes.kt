package com.axonix.app.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Central angular shape language for AXONIX.
 *
 * Panels, buttons, chips and tiles use straight chamfers and bevels so the whole app reads
 * as one metallic cyber control panel instead of rounded cards. Text always stays upright.
 */
object CyberShapes {
    /** Standard asymmetric panel: deep chamfer top-start and bottom-end, small bevel on the rest. */
    val Panel = CutCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomEnd = 16.dp, bottomStart = 4.dp)
    val PanelSmall = CutCornerShape(topStart = 10.dp, topEnd = 3.dp, bottomEnd = 10.dp, bottomStart = 3.dp)
    val Button = CutCornerShape(topStart = 10.dp, topEnd = 2.dp, bottomEnd = 10.dp, bottomStart = 2.dp)
    val Chip = CutCornerShape(topStart = 7.dp, topEnd = 2.dp, bottomEnd = 7.dp, bottomStart = 2.dp)
    val Board = CutCornerShape(topStart = 9.dp, topEnd = 2.dp, bottomEnd = 9.dp, bottomStart = 2.dp)
    val IconButton = CutCornerShape(topStart = 11.dp, topEnd = 3.dp, bottomEnd = 11.dp, bottomStart = 3.dp)
    val Tile = CutCornerShape(topStart = 11.dp, topEnd = 3.dp, bottomEnd = 11.dp, bottomStart = 3.dp)
    val Dialog = CutCornerShape(topStart = 20.dp, topEnd = 4.dp, bottomEnd = 20.dp, bottomStart = 4.dp)

    /** Hexagonal core panel used by the Game Library. */
    val Hex: Shape = HexagonShape()

    /** Panel shape driven by a chamfer size, used by shared panel cards. */
    fun panel(cut: Dp): Shape = CutCornerShape(
        topStart = cut,
        topEnd = cut * 0.22f,
        bottomEnd = cut,
        bottomStart = cut * 0.22f,
    )

    /** Tile shape driven by a chamfer size, used by grid tiles and game cards. */
    fun tile(cut: Dp): Shape = CutCornerShape(
        topStart = cut,
        topEnd = cut * 0.26f,
        bottomEnd = cut,
        bottomStart = cut * 0.26f,
    )
}

/**
 * Hexagonal panel shape: flat top and bottom, pointed left and right edges.
 * The taper is a fraction of the width so it scales with every supported screen size.
 */
class HexagonShape(private val taperFraction: Float = 0.06f) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val taper = size.width * taperFraction
        val half = size.height / 2f
        val path = Path().apply {
            moveTo(taper, 0f)
            lineTo(size.width - taper, 0f)
            lineTo(size.width, half)
            lineTo(size.width - taper, size.height)
            lineTo(taper, size.height)
            lineTo(0f, half)
            close()
        }
        return Outline.Generic(path)
    }
}

/** Reusable metallic and orange illumination brushes. */
object CyberBrushes {
    /** Silver metallic edge gradient used on panel, button and tile borders. */
    val Metallic = Brush.linearGradient(
        colors = listOf(
            Color(0xFFBFC3C8),
            Color(0xFF73777C),
            Color(0xFF3C4045),
            Color(0xFF73777C),
            Color(0xFFBFC3C8),
        ),
    )

    /** Dark metallic gradient for secondary surfaces. */
    val DarkSurface = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF202020),
            Color(0xFF191919),
            Color(0xFF111111),
        ),
    )

    /** Primary orange accent surface for important actions. */
    val Orange = Brush.linearGradient(
        colors = listOf(
            Color(0xFFFF8A2E),
            Color(0xFFFF6A00),
            Color(0xFFC24E00),
        ),
    )

    /** Subtle orange illumination that fades out along an edge. */
    val OrangeEdge = Brush.linearGradient(
        colors = listOf(
            Color(0xFFFF6A00),
            Color(0xFFFF6A00).copy(alpha = 0.55f),
            Color(0xFFFF6A00).copy(alpha = 0.10f),
        ),
    )

    /** Bright bevel highlight for the top edge of an orange button. */
    val OrangeBevel = Brush.linearGradient(
        colors = listOf(
            Color(0xFFFFD2A8),
            Color(0xFFFF8A2E),
            Color(0xFF9C3F00),
        ),
    )
}
