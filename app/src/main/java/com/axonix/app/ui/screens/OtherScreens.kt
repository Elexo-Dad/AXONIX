package com.axonix.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axonix.app.core.PackageManagerHelper
import com.axonix.app.ui.AxonixViewModel
import com.axonix.app.ui.ToolFeature
import com.axonix.app.ui.components.AppIcon
import com.axonix.app.ui.components.AxonixButton
import com.axonix.app.ui.components.EmptyState
import com.axonix.app.ui.components.ScreenTopBar
import com.axonix.app.ui.home.PanelCard
import com.axonix.app.ui.theme.AxonixColors
import com.axonix.app.ui.theme.AxonixTextStyles
import com.axonix.app.ui.theme.CyberBrushes
import com.axonix.app.ui.theme.CyberShapes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun NotificationsScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AxonixColors.Background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        ScreenTopBar(title = "Notifications", subtitle = "Messages from AXONIX", onBack = onBack)
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(CyberShapes.Panel)
                .background(AxonixColors.CardPrimary)
                .border(1.dp, CyberBrushes.Metallic, CyberShapes.Panel),
            contentAlignment = Alignment.Center,
        ) {
            EmptyState(
                title = "No notifications",
                description = "AXONIX will show important messages here. There are no notifications right now.",
                icon = Icons.Outlined.Notifications,
            )
        }
    }
}

@Composable
fun DownloadsScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AxonixColors.Background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        ScreenTopBar(title = "Downloads", subtitle = "Downloaded files", onBack = onBack)
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(CyberShapes.Panel)
                .background(AxonixColors.CardPrimary)
                .border(1.dp, CyberBrushes.Metallic, CyberShapes.Panel),
            contentAlignment = Alignment.Center,
        ) {
            EmptyState(
                title = "No downloads yet",
                description = "Downloaded tools and files will appear here in a future update.",
                icon = Icons.Outlined.Download,
            )
        }
    }
}

@Composable
fun ToolsScreen(
    onBack: () -> Unit,
    onOpenFeature: (ToolFeature) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AxonixColors.Background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        ScreenTopBar(title = "Tools", subtitle = "Game tools and utilities", onBack = onBack)
        Spacer(Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ToolFeature.gameTools.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { tool ->
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CyberShapes.Tile)
                                .background(AxonixColors.CardSecondary)
                                .border(1.dp, CyberBrushes.Metallic, CyberShapes.Tile)
                                .clickable { onOpenFeature(tool) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CyberShapes.PanelSmall)
                                    .background(AxonixColors.SurfaceRaised)
                                    .border(1.dp, CyberBrushes.Metallic, CyberShapes.PanelSmall),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = tool.icon,
                                    contentDescription = tool.label,
                                    tint = AxonixColors.TextPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tool.label,
                                    color = AxonixColors.TextPrimary,
                                    style = AxonixTextStyles.SectionHeading,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = tool.description,
                                    color = AxonixColors.TextMuted,
                                    style = AxonixTextStyles.Body,
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FeatureScreen(
    feature: ToolFeature,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AxonixColors.Background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        ScreenTopBar(title = feature.label, subtitle = "AXONIX Tools", onBack = onBack)
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            PanelCard(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
                cornerRadius = 20.dp,
                contentPadding = 20.dp,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CyberShapes.Tile)
                            .background(CyberBrushes.Orange)
                            .border(1.dp, CyberBrushes.OrangeBevel, CyberShapes.Tile),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = feature.icon,
                            contentDescription = feature.label,
                            tint = AxonixColors.TextPrimary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = feature.label,
                            color = AxonixColors.TextPrimary,
                            style = AxonixTextStyles.FeaturedTitle,
                            fontSize = 18.sp,
                        )
                        Text(
                            text = "Not available yet",
                            color = AxonixColors.Orange,
                            style = AxonixTextStyles.Button,
                            fontSize = 11.sp,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = feature.description,
                    color = AxonixColors.TextSecondary,
                    style = AxonixTextStyles.Body,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "This tool is planned for a future AXONIX update. It does not change your games, device settings or overlays yet.",
                    color = AxonixColors.TextMuted,
                    style = AxonixTextStyles.Body,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(14.dp))
                AxonixButton(
                    label = "Back",
                    onClick = onBack,
                    height = 36.dp,
                    filled = false,
                    textSize = 12.sp,
                )
            }
        }
    }
}

@Composable
fun GameInfoScreen(
    viewModel: AxonixViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val game = state.selectedGame
    val context = LocalContext.current
    val versionName by produceState<String?>(
        initialValue = null,
        key1 = game?.packageName,
    ) {
        val pkg = game?.packageName
        value = if (pkg == null) {
            null
        } else {
            withContext(Dispatchers.IO) { PackageManagerHelper.getVersionName(context, pkg) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AxonixColors.Background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        ScreenTopBar(title = "Game Info", subtitle = "Selected game details", onBack = onBack)
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            if (game == null) {
                EmptyState(
                    title = "No game selected",
                    description = "Add a game and select it to see its details here.",
                    icon = Icons.Outlined.Info,
                )
            } else {
                PanelCard(
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth(),
                    cornerRadius = 20.dp,
                    contentPadding = 20.dp,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CyberShapes.PanelSmall)
                                .background(AxonixColors.SurfaceRaised)
                                .border(1.dp, CyberBrushes.Metallic, CyberShapes.PanelSmall),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(
                                packageName = game.packageName,
                                contentDescription = game.name,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = game.name,
                                color = AxonixColors.TextPrimary,
                                style = AxonixTextStyles.FeaturedTitle,
                                fontSize = 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = game.packageName,
                                color = AxonixColors.TextMuted,
                                style = AxonixTextStyles.Technical,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    InfoRow(label = "Package name", value = game.packageName)
                    Spacer(Modifier.height(6.dp))
                    InfoRow(label = "Version", value = versionName ?: "Loading or unavailable")
                    Spacer(Modifier.height(6.dp))
                    InfoRow(label = "Status", value = "Installed")
                    Spacer(Modifier.height(14.dp))
                    AxonixButton(
                        label = "Open system app info",
                        onClick = { viewModel.openAppDetails(game.packageName) },
                        height = 36.dp,
                        filled = false,
                        textSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CyberShapes.PanelSmall)
            .background(AxonixColors.CardPrimary)
            .border(1.dp, CyberBrushes.Metallic, CyberShapes.PanelSmall)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = AxonixColors.TextMuted,
            style = AxonixTextStyles.Body,
            fontSize = 11.sp,
            modifier = Modifier.weight(0.4f),
        )
        Text(
            text = value,
            color = AxonixColors.TextPrimary,
            style = AxonixTextStyles.Technical,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.6f),
        )
    }
}
