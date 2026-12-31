package com.axonix.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axonix.app.ui.AxonixViewModel
import com.axonix.app.ui.components.AxonixButton
import com.axonix.app.ui.components.ScreenTopBar
import com.axonix.app.ui.home.PanelCard
import com.axonix.app.ui.theme.AxonixColors
import com.axonix.app.ui.theme.AxonixTextStyles
import com.axonix.app.ui.theme.CyberBrushes
import com.axonix.app.ui.theme.CyberShapes

@Composable
fun SettingsScreen(
    viewModel: AxonixViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshSystemState()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AxonixColors.Background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        ScreenTopBar(
            title = "Settings",
            subtitle = "Permissions and gaming session status",
            onBack = onBack,
            actions = {
                AxonixButton(
                    label = "Refresh",
                    onClick = { viewModel.refreshSystemState() },
                    height = 34.dp,
                    filled = false,
                    textSize = 11.sp,
                )
            },
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PanelCard(
                modifier = Modifier.weight(1f),
                cornerRadius = 18.dp,
                contentPadding = 14.dp,
            ) {
                Text(
                    text = "Permissions",
                    color = AxonixColors.TextPrimary,
                    style = AxonixTextStyles.SectionHeading,
                    fontSize = 14.sp,
                )
                Spacer(Modifier.height(8.dp))
                PermissionRow(
                    title = "Display over other apps",
                    description = "Required for future in-game overlays such as the crosshair and FPS meter.",
                    granted = state.overlayGranted,
                    actionLabel = if (state.overlayGranted) "Manage" else "Grant Permission",
                    onAction = viewModel::openOverlaySettings,
                )
                Spacer(Modifier.height(8.dp))
                PermissionRow(
                    title = "Usage Access",
                    description = "Required to track which library games you open during a gaming session. Recent tracking stays off without it.",
                    granted = state.usageAccessGranted,
                    actionLabel = if (state.usageAccessGranted) "Manage" else "Grant Permission",
                    onAction = viewModel::openUsageAccessSettings,
                )
                Spacer(Modifier.height(8.dp))
                PermissionRow(
                    title = "Notifications",
                    description = "Shows the ongoing notification while a gaming session is active.",
                    granted = state.notificationGranted,
                    actionLabel = when {
                        state.notificationGranted -> "Manage"
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> "Allow"
                        else -> null
                    },
                    onAction = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !state.notificationGranted) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.openNotificationSettings()
                        }
                    },
                )
                Spacer(Modifier.height(8.dp))
                PermissionRow(
                    title = "Modify System Settings",
                    description = "Allows AXONIX to change supported system display settings when a game tool needs them.",
                    granted = state.writeSettingsGranted,
                    actionLabel = if (state.writeSettingsGranted) "Manage" else "Grant Permission",
                    onAction = viewModel::openWriteSettingsSettings,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PanelCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    contentPadding = 14.dp,
                ) {
                    Text(
                        text = "Gaming Session",
                        color = AxonixColors.TextPrimary,
                        style = AxonixTextStyles.SectionHeading,
                        fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    StatusLine(
                        title = "Background service",
                        active = state.sessionActive,
                        activeText = "Active",
                        inactiveText = "Stopped",
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "A session starts when you tap Start Game. It shows an ongoing notification and tracks recent library games while it is on. Android can stop background work at any time, and the session ends when you stop it.",
                        color = AxonixColors.TextMuted,
                        style = AxonixTextStyles.Body,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                    )
                    if (state.sessionActive) {
                        Spacer(Modifier.height(8.dp))
                        AxonixButton(
                            label = "Stop Session",
                            onClick = viewModel::stopSession,
                            height = 34.dp,
                            textSize = 12.sp,
                        )
                    }
                }
                PanelCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    contentPadding = 14.dp,
                ) {
                    Text(
                        text = "Shizuku",
                        color = AxonixColors.TextPrimary,
                        style = AxonixTextStyles.SectionHeading,
                        fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    StatusLine(
                        title = "Connection",
                        active = state.shizukuConnected,
                        activeText = "Connected",
                        inactiveText = "Not connected",
                        activeColor = AxonixColors.ShizukuGreen,
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "AXONIX checks the running Shizuku service. The game library, carousel and recent games do not need Shizuku.",
                        color = AxonixColors.TextMuted,
                        style = AxonixTextStyles.Body,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                    )
                }
                PanelCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    contentPadding = 14.dp,
                ) {
                    Text(
                        text = "About",
                        color = AxonixColors.TextPrimary,
                        style = AxonixTextStyles.SectionHeading,
                        fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "AXONIX 1.1",
                        color = AxonixColors.TextSecondary,
                        style = AxonixTextStyles.Technical,
                        fontSize = 12.sp,
                    )
                    Text(
                        text = "Game library and recent games are stored locally on this device.",
                        color = AxonixColors.TextMuted,
                        style = AxonixTextStyles.Body,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String?,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CyberShapes.PanelSmall)
            .background(AxonixColors.CardPrimary)
            .border(1.dp, CyberBrushes.Metallic, CyberShapes.PanelSmall)
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (granted) AxonixColors.Orange else AxonixColors.TextMuted),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = title,
                color = AxonixColors.TextPrimary,
                style = AxonixTextStyles.SectionHeading,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (granted) "Granted" else "Not granted",
                color = if (granted) AxonixColors.Orange else AxonixColors.TextMuted,
                style = AxonixTextStyles.Navigation,
                fontSize = 10.sp,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = description,
            color = AxonixColors.TextMuted,
            style = AxonixTextStyles.Body,
            fontSize = 10.sp,
            lineHeight = 13.sp,
        )
        if (actionLabel != null) {
            Spacer(Modifier.height(6.dp))
            AxonixButton(
                label = actionLabel,
                onClick = onAction,
                height = 30.dp,
                textSize = 11.sp,
            )
        }
    }
}

@Composable
private fun StatusLine(
    title: String,
    active: Boolean,
    activeText: String,
    inactiveText: String,
    activeColor: Color = AxonixColors.Orange,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (active) activeColor else AxonixColors.TextMuted),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            color = AxonixColors.TextSecondary,
            style = AxonixTextStyles.Body,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = if (active) activeText else inactiveText,
            color = if (active) activeColor else AxonixColors.TextMuted,
            style = AxonixTextStyles.TechnicalStrong,
            fontSize = 11.sp,
        )
    }
}
