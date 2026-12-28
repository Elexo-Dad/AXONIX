package com.axonix.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.outlined.Monitor
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Notifications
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axonix.app.ui.theme.AxonixColors

private data class ToolItem(val label: String, val icon: ImageVector)

private val gameTools = listOf(
    ToolItem("Macro", Icons.Outlined.Tune),
    ToolItem("GFX Tool", Icons.Outlined.Monitor),
    ToolItem("Crosshair", Icons.Outlined.MyLocation),
    ToolItem("Sensitivity", Icons.AutoMirrored.Outlined.ShowChart),
    ToolItem("FPS Meter", Icons.Outlined.Speed),
    ToolItem("Record", Icons.Outlined.FiberManualRecord),
)

private data class RecentGame(
    val name: String,
    val lastPlayed: String,
    val icon: ImageVector,
)

private val recentGames = listOf(
    RecentGame("Free Fire", "2h ago", Icons.Outlined.SportsEsports),
    RecentGame("Minecraft", "1d ago", Icons.Outlined.SportsEsports),
)

@Composable
fun RightPanel(modifier: Modifier = Modifier, compact: Boolean) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
    ) {
        TopActionButtons(compact)
        GameToolsPanel(modifier = Modifier.weight(1f).fillMaxWidth(), compact = compact)
        RecentActivityPanel(compact)
    }
}

@Composable
private fun TopActionButtons(compact: Boolean) {
    val context = LocalContext.current
    val buttonSize = if (compact) 32.dp else 38.dp
    val iconSize = if (compact) 16.dp else 19.dp

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SquareIconButton(
            icon = Icons.Outlined.Notifications,
            contentDescription = "Notifications",
            onClick = { showToast(context, "Notifications clicked") },
            size = buttonSize,
            iconSize = iconSize,
        )
        SquareIconButton(
            icon = Icons.Outlined.Settings,
            contentDescription = "Settings",
            onClick = { showToast(context, "Settings clicked") },
            size = buttonSize,
            iconSize = iconSize,
        )
    }
}

/** UI placeholder grid only. No tool functionality is implemented. */
@Composable
private fun GameToolsPanel(modifier: Modifier = Modifier, compact: Boolean) {
    val spacing = if (compact) 6.dp else 8.dp

    PanelCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = if (compact) 10.dp else 12.dp,
    ) {
        Text(
            text = "Game Tools",
            color = AxonixColors.TextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 14.sp else 15.sp,
            maxLines = 1,
        )
        Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) {
            gameTools.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                ) {
                    rowItems.forEach { tool ->
                        ToolButton(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            tool = tool,
                            compact = compact,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolButton(modifier: Modifier = Modifier, tool: ToolItem, compact: Boolean) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(AxonixColors.SurfaceRaised)
            .clickable { showToast(context, "${tool.label} clicked") }
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = tool.icon,
            contentDescription = tool.label,
            tint = AxonixColors.TextPrimary,
            modifier = Modifier.size(if (compact) 16.dp else 20.dp),
        )
        Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
        Text(
            text = tool.label,
            color = AxonixColors.TextSecondary,
            fontSize = if (compact) 9.sp else 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RecentActivityPanel(compact: Boolean) {
    PanelCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        contentPadding = if (compact) 10.dp else 12.dp,
    ) {
        Text(
            text = "Recent",
            color = AxonixColors.TextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 14.sp else 15.sp,
            maxLines = 1,
        )
        Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
        recentGames.forEachIndexed { index, game ->
            if (index > 0) {
                Spacer(Modifier.height(if (compact) 6.dp else 8.dp))
            }
            RecentGameEntry(game = game, compact = compact)
        }
    }
}

@Composable
private fun RecentGameEntry(game: RecentGame, compact: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 28.dp else 34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(AxonixColors.SurfaceRaised),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = game.icon,
                contentDescription = null,
                tint = AxonixColors.TextSecondary,
                modifier = Modifier.size(if (compact) 15.dp else 18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = game.name,
                color = AxonixColors.TextPrimary,
                fontWeight = FontWeight.Medium,
                fontSize = if (compact) 11.sp else 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = game.lastPlayed,
                color = AxonixColors.TextMuted,
                fontSize = if (compact) 9.sp else 10.sp,
                maxLines = 1,
            )
        }
    }
}
