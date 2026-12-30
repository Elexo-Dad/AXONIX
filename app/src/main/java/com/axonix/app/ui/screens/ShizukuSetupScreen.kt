package com.axonix.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axonix.app.core.ShizukuConnectionState
import com.axonix.app.ui.AxonixViewModel
import com.axonix.app.ui.components.AxonixButton
import com.axonix.app.ui.components.ScreenTopBar
import com.axonix.app.ui.home.PanelCard
import com.axonix.app.ui.theme.AxonixColors
import com.axonix.app.ui.theme.AxonixTextStyles

private val ShizukuGreen = Color(0xFF4CAF50)

@Composable
fun ShizukuSetupScreen(
    viewModel: AxonixViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val shizukuState = state.shizukuState

    fun openDownload() {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/")))
    }

    fun openShizukuApp() {
        val intent = context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
        if (intent != null) {
            context.startActivity(intent)
        } else {
            openDownload()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AxonixColors.Background)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        ScreenTopBar(
            title = "Shizuku Setup",
            subtitle = "Connection status and setup steps",
            onBack = onBack,
        )
        Spacer(Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PanelCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                contentPadding = 14.dp,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (shizukuState == ShizukuConnectionState.CONNECTED) ShizukuGreen else AxonixColors.TextMuted),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (shizukuState) {
                                ShizukuConnectionState.NOT_INSTALLED -> "Not Installed"
                                ShizukuConnectionState.NOT_RUNNING -> "Not Running"
                                ShizukuConnectionState.PERMISSION_REQUIRED -> "Permission Required"
                                ShizukuConnectionState.CONNECTED -> "Connected"
                                ShizukuConnectionState.CONNECTION_LOST -> "Connection Lost"
                                ShizukuConnectionState.ERROR -> "Error"
                            },
                            color = if (shizukuState == ShizukuConnectionState.CONNECTED) ShizukuGreen else AxonixColors.TextPrimary,
                            style = AxonixTextStyles.SectionHeading,
                            fontSize = 14.sp,
                        )
                        Text(
                            text = when (shizukuState) {
                                ShizukuConnectionState.NOT_INSTALLED -> "Shizuku is not installed on this device."
                                ShizukuConnectionState.NOT_RUNNING -> "Shizuku is installed but its service is not running."
                                ShizukuConnectionState.PERMISSION_REQUIRED -> "Shizuku is running. AXONIX needs your authorization."
                                ShizukuConnectionState.CONNECTED -> "Shizuku is connected and authorized."
                                ShizukuConnectionState.CONNECTION_LOST -> "The Shizuku service disconnected."
                                ShizukuConnectionState.ERROR -> "An unexpected error occurred."
                            },
                            color = AxonixColors.TextMuted,
                            style = AxonixTextStyles.Body,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                        )
                    }
                }
            }

            when (shizukuState) {
                ShizukuConnectionState.NOT_INSTALLED -> {
                    PanelCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        contentPadding = 14.dp,
                    ) {
                        Text(
                            text = "Shizuku is not installed",
                            color = AxonixColors.TextPrimary,
                            style = AxonixTextStyles.SectionHeading,
                            fontSize = 14.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Install the official Shizuku application to use supported advanced features.",
                            color = AxonixColors.TextMuted,
                            style = AxonixTextStyles.Body,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                        )
                        Spacer(Modifier.height(10.dp))
                        AxonixButton(
                            label = "Download Shizuku",
                            onClick = { openDownload() },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                ShizukuConnectionState.NOT_RUNNING, ShizukuConnectionState.CONNECTION_LOST -> {
                    PanelCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        contentPadding = 14.dp,
                    ) {
                        Text(
                            text = "Start Shizuku Service",
                            color = AxonixColors.TextPrimary,
                            style = AxonixTextStyles.SectionHeading,
                            fontSize = 14.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Open Shizuku and start its service using a supported method. AXONIX cannot start the Shizuku service itself.",
                            color = AxonixColors.TextMuted,
                            style = AxonixTextStyles.Body,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                        )
                        Spacer(Modifier.height(10.dp))
                        AxonixButton(
                            label = "Open Shizuku",
                            onClick = { openShizukuApp() },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                ShizukuConnectionState.PERMISSION_REQUIRED -> {
                    PanelCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        contentPadding = 14.dp,
                    ) {
                        Text(
                            text = "AXONIX Permission Required",
                            color = AxonixColors.TextPrimary,
                            style = AxonixTextStyles.SectionHeading,
                            fontSize = 14.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Grant Shizuku access to AXONIX to enable supported system-level features.",
                            color = AxonixColors.TextMuted,
                            style = AxonixTextStyles.Body,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                        )
                        Spacer(Modifier.height(10.dp))
                        AxonixButton(
                            label = "Grant Permission",
                            onClick = { viewModel.requestShizukuPermission() },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                else -> {}
            }

            AxonixButton(
                label = "Check Connection",
                onClick = { viewModel.refreshShizuku() },
                modifier = Modifier.fillMaxWidth(),
                filled = false,
            )

            PanelCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                contentPadding = 14.dp,
            ) {
                Text(
                    text = "Setup Instructions",
                    color = AxonixColors.TextPrimary,
                    style = AxonixTextStyles.SectionHeading,
                    fontSize = 14.sp,
                )
                Spacer(Modifier.height(6.dp))
                val steps = listOf(
                    "1. Install the official Shizuku application.",
                    "2. Open Shizuku.",
                    "3. Start its service using a supported method.",
                    "4. Return to AXONIX.",
                    "5. Check the connection.",
                    "6. Grant AXONIX authorization when requested.",
                )
                steps.forEach { step ->
                    Text(
                        text = step,
                        color = AxonixColors.TextSecondary,
                        style = AxonixTextStyles.Body,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "On supported Android versions, wireless debugging can start Shizuku without a computer. Rooted devices can use the supported root-based method. The official Shizuku app handles its own pairing and service start.",
                    color = AxonixColors.TextMuted,
                    style = AxonixTextStyles.Body,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                )
            }
        }
    }
}
