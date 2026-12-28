package com.axonix.app.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axonix.app.ui.theme.AxonixColors

private data class GameAction(
    val icon: ImageVector,
    val description: String,
    val toastMessage: String,
)

private val gameActions = listOf(
    GameAction(Icons.Outlined.Settings, "Settings", "Settings clicked"),
    GameAction(Icons.Outlined.Folder, "Folder", "Folder clicked"),
    GameAction(Icons.Outlined.Info, "Information", "Game info clicked"),
)

private data class Shortcut(
    val label: String,
    val icon: ImageVector,
)

private val quickShortcuts = listOf(
    Shortcut("FPS Boost", Icons.Outlined.Speed),
    Shortcut("Crosshair", Icons.Outlined.MyLocation),
    Shortcut("Sensitivity", Icons.Outlined.Tune),
)

@Composable
fun CenterPanel(modifier: Modifier = Modifier, compact: Boolean) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
    ) {
        ShizukuStatusIndicator(compact)
        FeaturedGameCard(modifier = Modifier.weight(1f).fillMaxWidth(), compact = compact)
        QuickShortcutSection(compact)
    }
}

/** Static UI placeholder. No Shizuku detection or connection is performed. */
@Composable
private fun ShizukuStatusIndicator(compact: Boolean) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(AxonixColors.CardPrimary)
            .padding(
                horizontal = if (compact) 10.dp else 12.dp,
                vertical = if (compact) 5.dp else 6.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 7.dp else 8.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
        Text(
            text = "Shizuku: Connected",
            color = AxonixColors.TextPrimary,
            fontSize = if (compact) 11.sp else 12.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun FeaturedGameCard(modifier: Modifier = Modifier, compact: Boolean) {
    PanelCard(
        modifier = modifier,
        cornerRadius = 20.dp,
        contentPadding = if (compact) 10.dp else 14.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                GameBanner(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    compact = compact,
                )
                Spacer(Modifier.height(if (compact) 8.dp else 10.dp))
                Text(
                    text = "Free Fire",
                    color = AxonixColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 17.sp else 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Garena • Battle Royale",
                    color = AxonixColors.TextMuted,
                    fontSize = if (compact) 10.sp else 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            GameActionButtons(compact = compact)
        }
    }
}

/** Neutral, original banner placeholder. No copyrighted artwork is used. */
@Composable
private fun GameBanner(modifier: Modifier = Modifier, compact: Boolean) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF232323)),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val gridColor = Color(0xFF2C2C2C)
            val strokeWidth = 1.dp.toPx()
            val step = if (compact) 22.dp.toPx() else 30.dp.toPx()

            var x = step
            while (x < size.width) {
                drawLine(
                    color = gridColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = strokeWidth,
                )
                x += step
            }
            var y = step
            while (y < size.height) {
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = strokeWidth,
                )
                y += step
            }

            val ringCenter = Offset(size.width * 0.82f, size.height * 0.5f)
            val ringRadius = size.minDimension * 0.55f
            drawCircle(
                color = Color(0xFF2F2F2F),
                radius = ringRadius,
                center = ringCenter,
                style = Stroke(width = 8.dp.toPx()),
            )
            drawCircle(
                color = AxonixColors.Orange,
                radius = 4.dp.toPx(),
                center = Offset(ringCenter.x - ringRadius, ringCenter.y),
            )
        }

        Icon(
            imageVector = Icons.Outlined.SportsEsports,
            contentDescription = null,
            tint = Color(0xFF3A3A3A),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = if (compact) 10.dp else 16.dp)
                .size(if (compact) 42.dp else 62.dp),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(AxonixColors.Orange)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "FEATURED GAME",
                    color = AxonixColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.SportsEsports,
                    contentDescription = null,
                    tint = Color(0xFF6E6E6E),
                    modifier = Modifier.size(if (compact) 14.dp else 16.dp),
                )
                Text(
                    text = "Banner placeholder",
                    color = Color(0xFF6E6E6E),
                    fontSize = if (compact) 9.sp else 10.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun GameActionButtons(compact: Boolean) {
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(
            if (compact) 6.dp else 10.dp,
            Alignment.CenterVertically,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        gameActions.forEach { action ->
            CircleIconButton(
                icon = action.icon,
                contentDescription = action.description,
                onClick = { showToast(context, action.toastMessage) },
                size = if (compact) 32.dp else 38.dp,
                iconSize = if (compact) 16.dp else 18.dp,
            )
        }
    }
}

@Composable
private fun QuickShortcutSection(compact: Boolean) {
    val context = LocalContext.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
    ) {
        quickShortcuts.forEach { shortcut ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AxonixColors.CardSecondary)
                    .clickable { showToast(context, "${shortcut.label} clicked") }
                    .padding(
                        vertical = if (compact) 8.dp else 12.dp,
                        horizontal = 6.dp,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = shortcut.icon,
                    contentDescription = shortcut.label,
                    tint = AxonixColors.TextPrimary,
                    modifier = Modifier.size(if (compact) 18.dp else 22.dp),
                )
                Spacer(Modifier.height(if (compact) 3.dp else 6.dp))
                Text(
                    text = shortcut.label,
                    color = AxonixColors.TextPrimary,
                    fontWeight = FontWeight.Medium,
                    fontSize = if (compact) 11.sp else 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
