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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axonix.app.ui.AxonixScreen
import com.axonix.app.ui.AxonixUiState
import com.axonix.app.ui.ToolFeature
import com.axonix.app.ui.theme.AxonixColors
import com.axonix.app.ui.theme.AxonixTextStyles
import com.axonix.app.ui.theme.CyberBrushes
import com.axonix.app.ui.theme.CyberShapes

@Composable
fun AxonixHomeScreen(
    state: AxonixUiState,
    onNavigate: (AxonixScreen) -> Unit,
    onOpenFeature: (ToolFeature) -> Unit,
    onOpenAddGame: () -> Unit,
    onSelectGame: (String) -> Unit,
    onClearRecent: () -> Unit,
    onStartGame: () -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenShizuku: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AxonixColors.Background)
            // The app is immersive, so system bars are hidden. Pad only for a stable cutout
            // inset, not for transient bar insets, so the Dashboard never resizes on startup.
            .windowInsetsPadding(WindowInsets.displayCutout),
    ) {
        val compact = maxHeight < 400.dp
        val outerPadding = if (compact) 10.dp else 16.dp
        val panelSpacing = if (compact) 8.dp else 12.dp

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(
                        start = outerPadding,
                        end = outerPadding,
                        top = if (compact) 8.dp else 14.dp,
                        bottom = if (compact) 8.dp else 12.dp,
                    ),
                horizontalArrangement = Arrangement.spacedBy(panelSpacing),
            ) {
                LeftPanel(
                    modifier = Modifier
                        .weight(0.22f)
                        .fillMaxHeight(),
                    compact = compact,
                    searchQuery = state.searchQuery,
                    onSearchChange = onSearchChange,
                    onHome = { onNavigate(AxonixScreen.HOME) },
                    onOpenMyGames = { onNavigate(AxonixScreen.MY_GAMES) },
                    onOpenMacro = { onOpenFeature(ToolFeature.MACRO) },
                    onOpenTools = { onNavigate(AxonixScreen.TOOLS) },
                    onOpenDownloads = { onNavigate(AxonixScreen.DOWNLOADS) },
                    onOpenAccount = { onNavigate(AxonixScreen.ACCOUNT) },
                )
                CenterPanel(
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxHeight(),
                    compact = compact,
                    state = state,
                    onOpenAddGame = onOpenAddGame,
                    onOpenMyGames = { onNavigate(AxonixScreen.MY_GAMES) },
                    onSelectGame = onSelectGame,
                    onOpenFeature = onOpenFeature,
                )
                RightPanel(
                    modifier = Modifier
                        .weight(0.30f)
                        .fillMaxHeight(),
                    compact = compact,
                    state = state,
                    onOpenNotifications = { onNavigate(AxonixScreen.NOTIFICATIONS) },
                    onOpenSettings = { onNavigate(AxonixScreen.SETTINGS) },
                    onOpenFeature = onOpenFeature,
                    onSelectGame = onSelectGame,
                    onClearRecent = onClearRecent,
                )
            }
            AxonixBottomBar(
                compact = compact,
                onStartGame = onStartGame,
                onOpenShizuku = onOpenShizuku,
                onOpenSettings = { onNavigate(AxonixScreen.SETTINGS) },
            )
        }
    }
}

/** Fixed bottom bar with exactly three actions: Start Game, Shizuku and Settings. */
@Composable
private fun AxonixBottomBar(
    compact: Boolean,
    onStartGame: () -> Unit,
    onOpenShizuku: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AxonixColors.Background),
    ) {
        // Metallic separator with an orange illuminated start.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            AxonixColors.Orange,
                            AxonixColors.Border,
                            AxonixColors.BorderSubtle,
                        ),
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 12.dp else 16.dp,
                    vertical = if (compact) 6.dp else 8.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomBarAction(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.PlayArrow,
                label = "Start Game",
                emphasized = true,
                compact = compact,
                onClick = onStartGame,
            )
            BottomBarAction(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Security,
                label = "Shizuku",
                emphasized = false,
                compact = compact,
                onClick = onOpenShizuku,
            )
            BottomBarAction(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Settings,
                label = "Settings",
                emphasized = false,
                compact = compact,
                onClick = onOpenSettings,
            )
        }
    }
}

@Composable
private fun BottomBarAction(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    emphasized: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val shape = CyberShapes.Button
    Row(
        modifier = modifier
            .height(if (compact) 40.dp else 48.dp)
            .clip(shape)
            .background(if (emphasized) CyberBrushes.Orange else CyberBrushes.DarkSurface)
            .then(
                if (emphasized) {
                    Modifier.border(1.dp, CyberBrushes.OrangeBevel, shape)
                } else {
                    Modifier.border(1.dp, CyberBrushes.Metallic, shape)
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (emphasized) Color.White else AxonixColors.Silver,
            modifier = Modifier.size(
                when {
                    emphasized && compact -> 20.dp
                    emphasized -> 24.dp
                    compact -> 18.dp
                    else -> 20.dp
                },
            ),
        )
        Spacer(Modifier.width(if (compact) 6.dp else 8.dp))
        Text(
            text = label,
            color = AxonixColors.TextPrimary,
            style = AxonixTextStyles.Navigation.copy(
                fontWeight = if (emphasized) FontWeight.Bold else FontWeight.SemiBold,
            ),
            fontSize = when {
                emphasized && compact -> 13.sp
                emphasized -> 15.sp
                compact -> 12.sp
                else -> 13.sp
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
