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
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axonix.app.core.InstalledApp
import com.axonix.app.ui.AxonixViewModel
import com.axonix.app.ui.components.AppIcon
import com.axonix.app.ui.components.AxonixButton
import com.axonix.app.ui.components.AxonixSearchField
import com.axonix.app.ui.components.EmptyState
import com.axonix.app.ui.components.ScreenTopBar
import com.axonix.app.ui.theme.AxonixColors
import com.axonix.app.ui.theme.AxonixTextStyles
import com.axonix.app.ui.theme.CyberBrushes
import com.axonix.app.ui.theme.CyberShapes

@Composable
fun AddGameScreen(
    viewModel: AxonixViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }

    LaunchedEffect(Unit) {
        viewModel.loadInstalledApps()
    }

    val addedPackages = remember(state.games) {
        state.games.mapTo(HashSet()) { it.packageName }
    }
    val filteredApps = remember(state.installedApps, query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            state.installedApps
        } else {
            state.installedApps.filter {
                it.label.contains(trimmed, ignoreCase = true) ||
                    it.packageName.contains(trimmed, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AxonixColors.Background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        ScreenTopBar(
            title = "Add Game",
            subtitle = if (selected.isEmpty()) {
                "Choose installed apps to add to your library"
            } else {
                "${selected.size} selected"
            },
            onBack = onBack,
            actions = {
                AxonixButton(
                    label = if (selected.isEmpty()) "Add" else "Add (${selected.size})",
                    onClick = {
                        viewModel.addGames(selected.toList())
                        onDone()
                    },
                    enabled = selected.isNotEmpty(),
                )
            },
        )
        Spacer(Modifier.height(10.dp))
        AxonixSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Search installed apps...",
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(CyberShapes.Panel)
                .background(AxonixColors.CardPrimary)
                .border(1.dp, CyberBrushes.Metallic, CyberShapes.Panel),
        ) {
            when {
                state.installedAppsLoading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = AxonixColors.Orange,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Loading installed apps...",
                            color = AxonixColors.TextMuted,
                            style = AxonixTextStyles.Body,
                            fontSize = 12.sp,
                        )
                    }
                }

                state.installedApps.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = "No launchable apps found",
                        description = "No installed app with a launcher icon was found on this device.",
                        icon = Icons.Outlined.Apps,
                    )
                }

                filteredApps.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = "No apps match your search",
                        description = "Try another app name or package name.",
                        icon = Icons.Outlined.Search,
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(items = filteredApps, key = { it.packageName }) { app ->
                        val alreadyAdded = app.packageName in addedPackages
                        val isSelected = app.packageName in selected
                        InstalledAppRow(
                            app = app,
                            alreadyAdded = alreadyAdded,
                            selected = isSelected,
                            onToggle = {
                                if (!alreadyAdded) {
                                    if (isSelected) {
                                        selected.remove(app.packageName)
                                    } else {
                                        selected.add(app.packageName)
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InstalledAppRow(
    app: InstalledApp,
    alreadyAdded: Boolean,
    selected: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CyberShapes.PanelSmall)
            .background(if (selected) AxonixColors.SurfaceRaised else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.dp, AxonixColors.Orange, CyberShapes.PanelSmall)
                else Modifier.border(1.dp, CyberBrushes.Metallic, CyberShapes.PanelSmall),
            )
            .clickable(enabled = !alreadyAdded, onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CyberShapes.PanelSmall)
                .background(AxonixColors.CardSecondary)
                .border(1.dp, CyberBrushes.Metallic, CyberShapes.PanelSmall),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                packageName = app.packageName,
                contentDescription = app.label,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                color = if (alreadyAdded) AxonixColors.TextSecondary else AxonixColors.TextPrimary,
                style = AxonixTextStyles.BodyMedium,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = app.packageName,
                color = AxonixColors.TextMuted,
                style = AxonixTextStyles.Technical,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        when {
            alreadyAdded -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = AxonixColors.TextMuted,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "Added",
                    color = AxonixColors.TextMuted,
                    style = AxonixTextStyles.BodyMedium,
                    fontSize = 11.sp,
                )
            }

            selected -> Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CyberShapes.Chip)
                    .background(CyberBrushes.Orange)
                    .border(1.dp, CyberBrushes.OrangeBevel, CyberShapes.Chip),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Selected",
                    tint = AxonixColors.TextPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }

            else -> Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CyberShapes.Chip)
                    .background(AxonixColors.SurfaceRaised)
                    .border(1.dp, CyberBrushes.Metallic, CyberShapes.Chip),
            )
        }
    }
}
