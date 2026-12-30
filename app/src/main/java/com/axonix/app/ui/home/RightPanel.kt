package com.axonix.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axonix.app.data.GameEntry
import com.axonix.app.data.RecentEntry
import com.axonix.app.ui.AxonixUiState
import com.axonix.app.ui.ToolFeature
import com.axonix.app.ui.components.AppIcon
import com.axonix.app.ui.components.AxonixButton
import com.axonix.app.ui.formatRelativeTime
import com.axonix.app.ui.theme.AxonixColors
import com.axonix.app.ui.theme.AxonixTextStyles
import com.axonix.app.ui.theme.CyberBrushes
import com.axonix.app.ui.theme.CyberShapes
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
    onSelectGame: (String) -> Unit,
    onClearRecent: () -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        val spacing = if (compact) 8.dp else 12.dp
        // Recent keeps a bounded height, so Game Tools always keeps its space.
        val recentHeight = (maxHeight * 0.30f).coerceIn(
            if (compact) 88.dp else 100.dp,
            if (compact) 140.dp else 172.dp,
        )
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(spacing),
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
                height = recentHeight,
                recent = state.recent,
                games = state.games,
                onSelectGame = onSelectGame,
                onClearRecent = onClearRecent,
            )
        }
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
            style = AxonixTextStyles.SectionHeading,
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
    val shape = CyberShapes.Tile
    Column(
        modifier = modifier
            .clip(shape)
            .background(AxonixColors.SurfaceRaised)
            .border(1.dp, CyberBrushes.Metallic, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = tool.icon,
            contentDescription = tool.label,
            tint = AxonixColors.Silver,
            modifier = Modifier.size(if (compact) 16.dp else 20.dp),
        )
        Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
        Text(
            text = tool.label,
            color = AxonixColors.TextSecondary,
            style = AxonixTextStyles.Navigation,
            fontSize = if (compact) 9.sp else 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RecentActivityPanel(
    compact: Boolean,
    height: Dp,
    recent: List<RecentEntry>,
    games: List<GameEntry>,
    onSelectGame: (String) -> Unit,
    onClearRecent: () -> Unit,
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
        }.sortedByDescending { it.lastUsedAt }
    }
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            shape = CyberShapes.Dialog,
            containerColor = AxonixColors.CardSecondary,
            titleContentColor = AxonixColors.TextPrimary,
            textContentColor = AxonixColors.TextSecondary,
            title = {
                Text(
                    text = "Clear recent history?",
                    style = AxonixTextStyles.SectionHeading,
                    fontSize = 15.sp,
                )
            },
            text = {
                Text(
                    text = "All recent game entries will be deleted. This cannot be undone.",
                    style = AxonixTextStyles.Body,
                    fontSize = 12.sp,
                )
            },
            confirmButton = {
                AxonixButton(
                    label = "Clear",
                    onClick = {
                        showClearDialog = false
                        onClearRecent()
                    },
                    height = 34.dp,
                    textSize = 12.sp,
                )
            },
            dismissButton = {
                AxonixButton(
                    label = "Cancel",
                    onClick = { showClearDialog = false },
                    height = 34.dp,
                    filled = false,
                    textSize = 12.sp,
                )
            },
        )
    }

    PanelCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
        cornerRadius = 16.dp,
        contentPadding = if (compact) 10.dp else 12.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Recent",
                color = AxonixColors.TextPrimary,
                style = AxonixTextStyles.SectionHeading,
                fontSize = if (compact) 14.sp else 15.sp,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            CircleIconButton(
                icon = Icons.Outlined.DeleteOutline,
                contentDescription = "Clear recent history",
                onClick = { if (items.isNotEmpty()) showClearDialog = true },
                size = if (compact) 26.dp else 30.dp,
                iconSize = if (compact) 14.dp else 16.dp,
                modifier = Modifier.alpha(if (items.isNotEmpty()) 1f else 0.4f),
            )
        }
        Spacer(Modifier.height(if (compact) 5.dp else 8.dp))
        if (items.isEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 28.dp else 34.dp)
                        .clip(CyberShapes.PanelSmall)
                        .background(AxonixColors.SurfaceRaised)
                        .border(1.dp, CyberBrushes.Metallic, CyberShapes.PanelSmall),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SportsEsports,
                        contentDescription = null,
                        tint = AxonixColors.Silver,
                        modifier = Modifier.size(if (compact) 15.dp else 18.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "No recent games",
                        color = AxonixColors.TextSecondary,
                        style = AxonixTextStyles.BodyMedium,
                        fontSize = if (compact) 11.sp else 12.sp,
                        maxLines = 1,
                    )
                    Text(
                        text = "Launch a game to see it here.",
                        color = AxonixColors.TextMuted,
                        style = AxonixTextStyles.Body,
                        fontSize = if (compact) 9.sp else 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                items.forEachIndexed { index, item ->
                    key(item.packageName) {
                        if (index > 0) {
                            Spacer(Modifier.height(if (compact) 6.dp else 8.dp))
                        }
                        RecentGameEntry(
                            item = item,
                            now = now,
                            compact = compact,
                            onClick = { onSelectGame(item.packageName) },
                        )
                    }
                }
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
    val itemShape = CutCornerShape(topStart = 8.dp, topEnd = 2.dp, bottomEnd = 8.dp, bottomStart = 2.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(itemShape)
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 28.dp else 34.dp)
                .clip(CyberShapes.PanelSmall)
                .background(AxonixColors.SurfaceRaised)
                .border(1.dp, CyberBrushes.Metallic, CyberShapes.PanelSmall),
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
                style = AxonixTextStyles.BodyMedium,
                fontSize = if (compact) 11.sp else 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = formatRelativeTime(item.lastUsedAt, now),
                color = AxonixColors.TextMuted,
                style = AxonixTextStyles.Technical,
                fontSize = if (compact) 9.sp else 10.sp,
                maxLines = 1,
            )
        }
    }
}
