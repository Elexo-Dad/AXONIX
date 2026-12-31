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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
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
import com.axonix.app.ui.theme.AxonixColors
import com.axonix.app.ui.theme.AxonixTextStyles
import com.axonix.app.ui.theme.CyberBrushes
import com.axonix.app.ui.theme.CyberShapes

@Composable
fun PermissionOnboardingScreen(
    viewModel: AxonixViewModel,
    onContinue: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshSystemState()
    }

    val items = listOf(
        PermissionOnboardingItem(
            title = "Display over other apps",
            description = "Needed for future in-game overlays such as the crosshair and FPS meter.",
            granted = state.overlayGranted,
            optional = true,
            onGrant = viewModel::openOverlaySettings,
        ),
        PermissionOnboardingItem(
            title = "Usage Access",
            description = "Needed to track which library games you open during a gaming session.",
            granted = state.usageAccessGranted,
            optional = true,
            onGrant = viewModel::openUsageAccessSettings,
        ),
        PermissionOnboardingItem(
            title = "Notifications",
            description = "Shows the ongoing notification while a gaming session is active.",
            granted = state.notificationGranted,
            optional = true,
            onGrant = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !state.notificationGranted) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.openNotificationSettings()
                }
            },
        ),
        PermissionOnboardingItem(
            title = "Modify System Settings",
            description = "Allows AXONIX to change supported system display settings, for example screen brightness.",
            granted = state.writeSettingsGranted,
            optional = true,
            onGrant = viewModel::openWriteSettingsSettings,
        ),
        PermissionOnboardingItem(
            title = "Shizuku",
            description = "Optional helper service. AXONIX checks its real connection status; the game library does not need it.",
            granted = state.shizukuConnected,
            optional = true,
            onGrant = { viewModel.refreshSystemState() },
        ),
    )

    val grantedCount = items.count { it.granted }
    val progress = if (items.isEmpty()) 1f else grantedCount.toFloat() / items.size.toFloat()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AxonixColors.Background)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = "AXONIX",
            color = AxonixColors.TextPrimary,
            style = AxonixTextStyles.HeroItalic,
            fontSize = 26.sp,
            letterSpacing = 3.sp,
        )
        Text(
            text = "Permission setup",
            color = AxonixColors.Orange,
            style = AxonixTextStyles.SectionHeading,
            fontSize = 16.sp,
        )
        Text(
            text = "Grant only the permissions you want. All are optional and you can change them later in Settings.",
            color = AxonixColors.TextMuted,
            style = AxonixTextStyles.Body,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        )
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CutCornerShape(2.dp)),
            color = AxonixColors.Orange,
            trackColor = AxonixColors.SurfaceRaised,
        )
        Text(
            text = "$grantedCount of ${items.size} granted",
            color = AxonixColors.TextSecondary,
            style = AxonixTextStyles.Technical,
            fontSize = 11.sp,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items.forEach { item ->
                PermissionOnboardingRow(item = item)
            }
        }
        AxonixButton(
            label = "Continue",
            onClick = {
                viewModel.completeOnboarding()
                onContinue()
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = "You can revisit these in Settings at any time.",
            color = AxonixColors.TextMuted,
            fontSize = 10.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

private data class PermissionOnboardingItem(
    val title: String,
    val description: String,
    val granted: Boolean,
    val optional: Boolean,
    val onGrant: () -> Unit,
)

@Composable
private fun PermissionOnboardingRow(item: PermissionOnboardingItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CyberShapes.Tile)
            .background(AxonixColors.CardSecondary)
            .border(1.dp, CyberBrushes.Metallic, CyberShapes.Tile)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(
                    if (item.granted) {
                        if (item.title == "Shizuku") AxonixColors.ShizukuGreen else AxonixColors.Orange
                    } else AxonixColors.TextMuted,
                ),
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = item.title,
                    color = AxonixColors.TextPrimary,
                    style = AxonixTextStyles.SectionHeading,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.optional) {
                    Text(
                        text = "Optional",
                        color = AxonixColors.TextMuted,
                        style = AxonixTextStyles.BodyMedium,
                        fontSize = 9.sp,
                    )
                }
            }
            Text(
                text = item.description,
                color = AxonixColors.TextMuted,
                style = AxonixTextStyles.Body,
                fontSize = 10.sp,
                lineHeight = 13.sp,
            )
            Text(
                text = if (item.granted) "Granted" else "Not granted",
                color = if (item.granted) {
                    if (item.title == "Shizuku") AxonixColors.ShizukuGreen else AxonixColors.Orange
                } else AxonixColors.TextSecondary,
                style = AxonixTextStyles.BodyMedium,
                fontSize = 10.sp,
            )
        }
        if (!item.granted) {
            AxonixButton(
                label = "Grant",
                onClick = item.onGrant,
                height = 30.dp,
                textSize = 11.sp,
            )
        } else {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CyberShapes.Chip)
                    .background(AxonixColors.SurfaceRaised)
                    .border(1.dp, CyberBrushes.Metallic, CyberShapes.Chip),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "OK",
                    color = if (item.title == "Shizuku") AxonixColors.ShizukuGreen else AxonixColors.Orange,
                    style = AxonixTextStyles.Button,
                    fontSize = 10.sp,
                )
            }
        }
    }
}
