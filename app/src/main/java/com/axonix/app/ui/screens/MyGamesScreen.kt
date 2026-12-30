package com.axonix.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axonix.app.ui.AxonixViewModel
import com.axonix.app.ui.components.AppIcon
import com.axonix.app.ui.components.AxonixButton
import com.axonix.app.ui.components.EmptyState
import com.axonix.app.ui.components.ScreenTopBar
import com.axonix.app.ui.theme.AxonixColors
import com.axonix.app.ui.theme.AxonixTextStyles
import com.axonix.app.ui.theme.CyberBrushes
import com.axonix.app.ui.theme.CyberShapes

@Composable
fun MyGamesScreen(
    viewModel: AxonixViewModel,
    onBack: () -> Unit,
    onAddGame: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AxonixColors.Background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        ScreenTopBar(
            title = "My Games",
            subtitle = if (state.games.isEmpty()) "No games in library" else "${state.games.size} in library",
            onBack = onBack,
            actions = {
                AxonixButton(label = "+ Add Game", onClick = onAddGame, height = 36.dp, textSize = 12.sp)
            },
        )
        Spacer(Modifier.height(10.dp))
        if (state.games.isEmpty()) {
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
                    title = "Your library is empty",
                    description = "Add installed games to build your library. They appear in the home carousel in the order you add them.",
                    actionLabel = "Add Game",
                    onAction = onAddGame,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(items = state.games, key = { it.packageName }) { game ->
                    val selected = game.packageName == state.selectedPackage
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CyberShapes.Tile)
                            .background(if (selected) AxonixColors.SurfaceRaised else AxonixColors.CardPrimary)
                            .then(
                                if (selected) Modifier.border(1.dp, AxonixColors.Orange, CyberShapes.Tile)
                                else Modifier.border(1.dp, CyberBrushes.Metallic, CyberShapes.Tile),
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CyberShapes.PanelSmall)
                                .background(AxonixColors.CardSecondary)
                                .border(1.dp, CyberBrushes.Metallic, CyberShapes.PanelSmall),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(
                                packageName = game.packageName,
                                contentDescription = game.name,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(5.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = game.name,
                                    color = AxonixColors.TextPrimary,
                                    style = AxonixTextStyles.SectionHeading,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CyberShapes.Chip)
                                            .background(CyberBrushes.Orange)
                                            .border(1.dp, CyberBrushes.OrangeBevel, CyberShapes.Chip)
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = "Selected",
                                            color = AxonixColors.TextPrimary,
                                            style = AxonixTextStyles.Navigation.copy(fontWeight = FontWeight.Bold),
                                            fontSize = 9.sp,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = game.packageName,
                                color = AxonixColors.TextMuted,
                                style = AxonixTextStyles.Technical,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (!selected) {
                            Box(
                                modifier = Modifier
                                    .height(32.dp)
                                    .clip(CyberShapes.Button)
                                    .background(CyberBrushes.Orange)
                                    .border(1.dp, CyberBrushes.OrangeBevel, CyberShapes.Button)
                                    .clickable { viewModel.selectGame(game.packageName) }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Select",
                                    color = AxonixColors.TextPrimary,
                                    style = AxonixTextStyles.Button,
                                    fontSize = 11.sp,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CyberShapes.PanelSmall)
                                .background(AxonixColors.CardSecondary)
                                .border(1.dp, CyberBrushes.Metallic, CyberShapes.PanelSmall)
                                .clickable { viewModel.removeGame(game.packageName) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Remove ${game.name}",
                                tint = AxonixColors.TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
