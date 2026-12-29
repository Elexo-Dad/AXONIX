package com.axonix.app.ui.home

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axonix.app.data.GameEntry
import com.axonix.app.data.RecentEntry
import com.axonix.app.ui.AxonixUiState
import com.axonix.app.ui.ToolFeature
import com.axonix.app.ui.components.AppIcon
import com.axonix.app.ui.formatRelativeTime
import com.axonix.app.ui.theme.AxonixColors
import kotlinx.coroutines.delay

private data class RecentDisplay(
    val packageName: String,
    val label: String,
    val lastUsedAt: Long,
)

@Composable
fun RightPanel(
    modifier: Modifier = Modifier,
    compact: Boolean,
    state: AxonixUiState,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFeature: (ToolFeature) -> Unit,
    onLaunchGame: (String) -> Unit,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
    ) {
        TopActionButtons(
            compact = compact,
            onOpenNotifications = onOpenNotifications,
            onOpenSettings = onOpenSettings,
        )
        GameToolsPanel(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            compact = compact,
            onOpenFeature = onOpenFeature,
        )
        RecentActivityPanel(
            compact = compact,
            recent = state.recent,
            games = state.games,
            onLaunchGame = onLaunchGame,
        )
    }
}

@Composable
private fun TopActionButtons(
    compact: Boolean,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
) {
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
            onClick = onOpenNotifications,
            size = buttonSize,
            iconSize = iconSize,
        )
        SquareIconButton(
            icon = Icons.Outlined.Settings,
            contentDescription = "Settings",
            onClick = onOpenSettings,
            size = buttonSize,
            iconSize = iconSize,
        )
    }
}

@Composable
private fun GameToolsPanel(
    modifier: Modifier = Modifier,
    compact: Boolean,
    onOpenFeature: (ToolFeature) -> Unit,
) {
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
            ToolFeature.gameTools.chunked(3).forEach { rowItems ->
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
                            onClick = { onOpenFeature(tool) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolButton(
    modifier: Modifier = Modifier,
    tool: ToolFeature,
    compact: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(AxonixColors.SurfaceRaised)
            .clickable(onClick = onClick)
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
private fun RecentActivityPanel(
    compact: Boolean,
    recent: List<RecentEntry>,
    games: List<GameEntry>,
    onLaunchGame: (String) -> Unit,
) {
    val now by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(30_000L)
            value = System.currentTimeMillis()
        }
    }
    val items = remember(recent, games) {
        val labels = games.associate { it.packageName to it.name }
        recent.mapNotNull { entry ->
            labels[entry.packageName]?.let { label ->
                RecentDisplay(entry.packageName, label, entry.lastUsedAt)
            }
        }.take(2)
    }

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
        if (items.isEmpty()) {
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
                        imageVector = Icons.Outlined.SportsEsports,
                        contentDescription = null,
                        tint = AxonixColors.TextMuted,
                        modifier = Modifier.size(if (compact) 15.dp else 18.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "No recent games",
                        color = AxonixColors.TextSecondary,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (compact) 11.sp else 12.sp,
                        maxLines = 1,
                    )
                    Text(
                        text = "Launch a game to see it here.",
                        color = AxonixColors.TextMuted,
                        fontSize = if (compact) 9.sp else 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            items.forEachIndexed { index, item ->
                if (index > 0) {
                    Spacer(Modifier.height(if (compact) 6.dp else 8.dp))
                }
                RecentGameEntry(
                    item = item,
                    now = now,
                    compact = compact,
                    onClick = { onLaunchGame(item.packageName) },
                )
            }
        }
    }
}

@Composable
private fun RecentGameEntry(
    item: RecentDisplay,
    now: Long,
    compact: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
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
            AppIcon(
                packageName = item.packageName,
                contentDescription = item.label,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.label,
                color = AxonixColors.TextPrimary,
                fontWeight = FontWeight.Medium,
                fontSize = if (compact) 11.sp else 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = formatRelativeTime(item.lastUsedAt, now),
                color = AxonixColors.TextMuted,
                fontSize = if (compact) 9.sp else 10.sp,
                maxLines = 1,
            )
        }
    }
}
