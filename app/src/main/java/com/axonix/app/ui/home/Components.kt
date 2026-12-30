package com.axonix.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.axonix.app.ui.theme.AxonixColors
import com.axonix.app.ui.theme.CyberBrushes
import com.axonix.app.ui.theme.CyberShapes

/**
 * Standard AXONIX panel: angular chamfered shape, dark layered surface, metallic border
 * and a small orange illuminated edge notch. Used by every screen for one cohesive look.
 */
@Composable
fun PanelCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    backgroundColor: Color = AxonixColors.CardSecondary,
    contentPadding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = remember(cornerRadius) { CyberShapes.panel(cornerRadius) }
    Column(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .border(width = 1.dp, brush = CyberBrushes.Metallic, shape = shape)
            .drawWithContent {
                drawContent()
                // Inner bevel: orange illumination notch, then a silver highlight run.
                val cutPx = cornerRadius.toPx()
                val edgeY = 2.dp.toPx()
                val notchStart = cutPx + 6.dp.toPx()
                val notchEnd = notchStart + 34.dp.toPx()
                drawLine(
                    brush = CyberBrushes.OrangeEdge,
                    start = Offset(notchStart, edgeY),
                    end = Offset(notchEnd, edgeY),
                    strokeWidth = 2.dp.toPx(),
                )
                val highlightStart = notchEnd + 6.dp.toPx()
                val highlightEnd = (size.width - cutPx * 1.3f).coerceAtLeast(highlightStart)
                if (highlightEnd > highlightStart) {
                    drawLine(
                        color = AxonixColors.Silver.copy(alpha = 0.30f),
                        start = Offset(highlightStart, edgeY),
                        end = Offset(highlightEnd, edgeY),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }
            .padding(contentPadding),
        content = content,
    )
}

/** Small angular dark button with a white/silver line icon. */
@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    iconSize: Dp = 18.dp,
) {
    val shape = CyberShapes.IconButton
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(AxonixColors.CardSecondary)
            .border(1.dp, CyberBrushes.Metallic, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = AxonixColors.Silver,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** Small angular dark button with a white/silver line icon and beveled metallic border. */
@Composable
fun SquareIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    iconSize: Dp = 19.dp,
) {
    val shape = CyberShapes.IconButton
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(AxonixColors.CardSecondary)
            .border(1.dp, CyberBrushes.Metallic, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = AxonixColors.TextPrimary,
            modifier = Modifier.size(iconSize),
        )
    }
}
