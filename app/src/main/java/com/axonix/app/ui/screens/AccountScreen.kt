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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axonix.app.ui.AxonixViewModel
import com.axonix.app.ui.components.AppIcon
import com.axonix.app.ui.components.ScreenTopBar
import com.axonix.app.ui.home.PanelCard
import com.axonix.app.ui.theme.AxonixColors
import com.axonix.app.ui.theme.AxonixTextStyles
import com.axonix.app.ui.theme.CyberBrushes
import com.axonix.app.ui.theme.CyberShapes

@Composable
fun AccountScreen(
    viewModel: AxonixViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGameInfo: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selected = state.selectedGame

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AxonixColors.Background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        ScreenTopBar(
            title = "Account",
            subtitle = "Profile and game controls",
            onBack = onBack,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PanelCard(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight(),
                cornerRadius = 18.dp,
                contentPadding = 16.dp,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CyberShapes.PanelSmall)
                            .background(AxonixColors.SurfaceRaised)
                            .border(1.dp, CyberBrushes.Metallic, CyberShapes.PanelSmall),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = "Avatar",
                            tint = AxonixColors.TextSecondary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Guest User",
                            color = AxonixColors.TextPrimary,
                            style = AxonixTextStyles.SectionHeading,
                            fontSize = 16.sp,
                        )
                        Text(
                            text = "ID: 100001",
                            color = AxonixColors.TextMuted,
                            style = AxonixTextStyles.Technical,
                            fontSize = 12.sp,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Local guest profile. No account is created or uploaded.",
                    color = AxonixColors.TextMuted,
                    style = AxonixTextStyles.Body,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.weight(1f))
                if (selected != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CyberShapes.PanelSmall)
                                .background(AxonixColors.CardPrimary)
                                .border(1.dp, CyberBrushes.Metallic, CyberShapes.PanelSmall),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(
                                packageName = selected.packageName,
                                contentDescription = selected.name,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Selected game",
                                color = AxonixColors.TextMuted,
                                style = AxonixTextStyles.Body,
                                fontSize = 9.sp,
                            )
                            Text(
                                text = selected.name,
                                color = AxonixColors.TextPrimary,
                                style = AxonixTextStyles.BodyMedium,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                } else {
                    Text(
                        text = "No game selected",
                        color = AxonixColors.TextMuted,
                        style = AxonixTextStyles.Body,
                        fontSize = 11.sp,
                    )
                }
            }
            PanelCard(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight(),
                cornerRadius = 18.dp,
                contentPadding = 16.dp,
            ) {
                Text(
                    text = "Game Controls",
                    color = AxonixColors.TextPrimary,
                    style = AxonixTextStyles.SectionHeading,
                    fontSize = 14.sp,
                )
                Spacer(Modifier.height(8.dp))
                AccountActionRow(
                    icon = Icons.Outlined.Settings,
                    title = "App Settings",
                    subtitle = "Permissions, gaming session and Shizuku status",
                    onClick = onOpenSettings,
                )
                Spacer(Modifier.height(8.dp))
                AccountActionRow(
                    icon = Icons.Outlined.Folder,
                    title = "App Details",
                    subtitle = if (selected != null) {
                        "Open system app info for ${selected.name}"
                    } else {
                        "Add a game to open its app info"
                    },
                    enabled = selected != null,
                    onClick = { selected?.let { viewModel.openAppDetails(it.packageName) } },
                )
                Spacer(Modifier.height(8.dp))
                AccountActionRow(
                    icon = Icons.Outlined.Info,
                    title = "Game Info",
                    subtitle = if (selected != null) {
                        "Details for ${selected.name}"
                    } else {
                        "Add a game to see its details"
                    },
                    enabled = selected != null,
                    onClick = onOpenGameInfo,
                )
            }
        }
    }
}

@Composable
private fun AccountActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CyberShapes.PanelSmall)
            .background(AxonixColors.CardPrimary)
            .border(1.dp, CyberBrushes.Metallic, CyberShapes.PanelSmall)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(10.dp)
            .alpha(if (enabled) 1f else 0.45f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CyberShapes.PanelSmall)
                .background(CyberBrushes.Orange)
                .border(1.dp, CyberBrushes.OrangeBevel, CyberShapes.PanelSmall),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AxonixColors.TextPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = AxonixColors.TextPrimary,
                style = AxonixTextStyles.SectionHeading,
                fontSize = 12.sp,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                color = AxonixColors.TextMuted,
                style = AxonixTextStyles.Body,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = AxonixColors.TextMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}
