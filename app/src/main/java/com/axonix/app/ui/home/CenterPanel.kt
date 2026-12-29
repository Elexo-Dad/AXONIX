package com.axonix.app.ui.home

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axonix.app.data.GameEntry
import com.axonix.app.ui.AxonixUiState
import com.axonix.app.ui.ToolFeature
import com.axonix.app.ui.components.AppIcon
import com.axonix.app.ui.theme.AxonixColors
import kotlin.math.abs
import kotlin.math.roundToInt

// Circular indexing helpers. They never return an invalid index for a non-empty list.
internal fun circularIndex(index: Int, count: Int): Int {
    if (count <= 0) return 0
    return ((index % count) + count) % count
}

internal fun circularNextIndex(currentIndex: Int, gameCount: Int): Int {
    if (gameCount <= 0) return 0
    return (currentIndex + 1) % gameCount
}

internal fun circularPreviousIndex(currentIndex: Int, gameCount: Int): Int {
    if (gameCount <= 0) return 0
    return (currentIndex - 1 + gameCount) % gameCount
}

@Composable
fun CenterPanel(
    modifier: Modifier = Modifier,
    compact: Boolean,
    state: AxonixUiState,
    onOpenAddGame: () -> Unit,
    onOpenMyGames: () -> Unit,
    onSelectGame: (String) -> Unit,
    onOpenFeature: (ToolFeature) -> Unit,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
    ) {
        ShizukuStatusIndicator(connected = state.shizukuConnected, compact = compact)
        GameLibraryCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            compact = compact,
            allGames = state.games,
            query = state.searchQuery,
            selectedPackage = state.selectedPackage,
            onAddGame = onOpenAddGame,
            onManage = onOpenMyGames,
            onSelectGame = onSelectGame,
        )
        QuickShortcutSection(compact = compact, onOpenFeature = onOpenFeature)
    }
}

@Composable
private fun ShizukuStatusIndicator(connected: Boolean, compact: Boolean) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(AxonixColors.CardPrimary)
            .padding(
                horizontal = if (compact) 10.dp else 12.dp,
                vertical = if (compact) 5.dp else 6.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 7.dp else 8.dp)
                .clip(CircleShape)
                .background(if (connected) AxonixColors.TextPrimary else AxonixColors.TextMuted),
        )
        Text(
            text = if (connected) "Shizuku: Connected" else "Shizuku: Not connected",
            color = AxonixColors.TextPrimary,
            fontSize = if (compact) 11.sp else 12.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun GameLibraryCard(
    modifier: Modifier = Modifier,
    compact: Boolean,
    allGames: List<GameEntry>,
    query: String,
    selectedPackage: String?,
    onAddGame: () -> Unit,
    onManage: () -> Unit,
    onSelectGame: (String) -> Unit,
) {
    val visibleGames = remember(allGames, query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            allGames
        } else {
            allGames.filter {
                it.name.contains(trimmed, ignoreCase = true) ||
                    it.packageName.contains(trimmed, ignoreCase = true)
            }
        }
    }

    PanelCard(
        modifier = modifier,
        cornerRadius = 20.dp,
        contentPadding = if (compact) 10.dp else 14.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "GAME LIBRARY",
                    color = AxonixColors.Orange,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 9.sp else 10.sp,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                )
                if (allGames.isNotEmpty()) {
                    Text(
                        text = if (allGames.size == 1) "1 game" else "${allGames.size} games",
                        color = AxonixColors.TextMuted,
                        fontSize = if (compact) 9.sp else 10.sp,
                        maxLines = 1,
                    )
                }
            }
            if (allGames.isNotEmpty()) {
                Text(
                    text = "Manage",
                    color = AxonixColors.TextSecondary,
                    fontWeight = FontWeight.Medium,
                    fontSize = if (compact) 10.sp else 11.sp,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onManage)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(if (compact) 26.dp else 30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(AxonixColors.Orange)
                        .clickable(onClick = onAddGame),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Add Game",
                        tint = AxonixColors.TextPrimary,
                        modifier = Modifier.size(if (compact) 16.dp else 18.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(if (compact) 4.dp else 6.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds(),
        ) {
            when {
                allGames.isEmpty() -> EmptyLibraryState(compact = compact, onAddGame = onAddGame)

                visibleGames.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No games match your search.",
                        color = AxonixColors.TextMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    )
                }

                else -> {
                    val selectedIndex = visibleGames
                        .indexOfFirst { it.packageName == selectedPackage }
                        .let { if (it >= 0) it else 0 }
                    GameCarousel(
                        games = visibleGames,
                        selectedIndex = selectedIndex,
                        onSelectIndex = { index ->
                            visibleGames.getOrNull(index)?.let { onSelectGame(it.packageName) }
                        },
                        compact = compact,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryState(compact: Boolean, onAddGame: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (!compact) {
            Text(
                text = "Your game library is empty",
                color = AxonixColors.TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
            )
            Spacer(Modifier.height(6.dp))
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(AxonixColors.Orange)
                .clickable(onClick = onAddGame)
                .padding(
                    horizontal = if (compact) 18.dp else 24.dp,
                    vertical = if (compact) 8.dp else 11.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = AxonixColors.TextPrimary,
                modifier = Modifier.size(if (compact) 17.dp else 20.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Add Game",
                color = AxonixColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 13.sp else 15.sp,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Choose installed apps to add",
            color = AxonixColors.TextMuted,
            fontSize = if (compact) 9.sp else 10.sp,
            maxLines = 1,
        )
    }
}

/**
 * Infinite horizontal game carousel.
 * Visible slots are -2..2 around the selected game. The outer slots are clipped by the
 * container so more games are clearly visible outside the viewport. Swiping right selects
 * the previous game and swiping left selects the next game with circular indexing.
 */
@Composable
private fun GameCarousel(
    games: List<GameEntry>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    compact: Boolean,
) {
    val count = games.size
    if (count == 0) return
    val safeSelected = selectedIndex.coerceIn(0, count - 1)
    val nameBlock = if (compact) 14.dp else 18.dp
    val slots = when {
        count == 1 -> listOf(0)
        count == 2 -> listOf(-1, 0, 1)
        else -> listOf(-2, -1, 0, 1, 2)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
    ) {
        val density = LocalDensity.current
        val widthPx = constraints.maxWidth.toFloat()
        val itemStepPx = widthPx * 0.255f
        val selectedSize = minOf(maxWidth * 0.20f, maxHeight - nameBlock - 4.dp).coerceAtLeast(32.dp)
        val neighborSize = selectedSize * 0.76f
        val outerSize = selectedSize * 0.62f
        val nameMaxWidth = maxWidth * 0.42f
        val flingThresholdPx = with(density) { 380.dp.toPx() }

        var dragOffset by remember(count) { mutableFloatStateOf(0f) }
        val latestSelected by rememberUpdatedState(safeSelected)
        val latestCount by rememberUpdatedState(count)
        val latestSelect by rememberUpdatedState(onSelectIndex)
        val latestStep by rememberUpdatedState(itemStepPx)

        val dragState = rememberDraggableState { delta ->
            if (latestCount > 1) {
                dragOffset = (dragOffset + delta).coerceIn(-latestStep, latestStep)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStopped = { velocity ->
                        if (latestCount > 1) {
                            val step = latestStep
                            val threshold = step * 0.22f
                            val direction = when {
                                dragOffset > threshold || velocity > flingThresholdPx -> 1
                                dragOffset < -threshold || velocity < -flingThresholdPx -> -1
                                else -> 0
                            }
                            if (direction == 0) {
                                animate(
                                    initialValue = dragOffset,
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 160),
                                ) { value, _ -> dragOffset = value }
                            } else {
                                animate(
                                    initialValue = dragOffset,
                                    targetValue = direction * step,
                                    animationSpec = tween(durationMillis = 160),
                                ) { value, _ -> dragOffset = value }
                                val oldIndex = latestSelected
                                val newIndex = if (direction > 0) {
                                    circularPreviousIndex(oldIndex, latestCount)
                                } else {
                                    circularNextIndex(oldIndex, latestCount)
                                }
                                dragOffset = 0f
                                latestSelect(circularIndex(newIndex, latestCount))
                            }
                        }
                    },
                ),
        ) {
            slots.forEach { slot ->
                val gameIndex = circularIndex(safeSelected + slot, count)
                val game = games[gameIndex]
                val isSelected = slot == 0
                val distance = abs(slot)
                val iconSize = when (distance) {
                    0 -> selectedSize
                    1 -> neighborSize
                    else -> outerSize
                }
                val alpha = when (distance) {
                    0 -> 1f
                    1 -> 0.6f
                    else -> 0.3f
                }
                val x = slot * itemStepPx + dragOffset
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset { IntOffset(x.roundToInt(), 0) }
                        .alpha(alpha),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(iconSize)
                            .clip(RoundedCornerShape(iconSize * 0.26f))
                            .background(if (isSelected) AxonixColors.SurfaceRaised else AxonixColors.CardPrimary)
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        width = 2.dp,
                                        color = AxonixColors.Orange,
                                        shape = RoundedCornerShape(iconSize * 0.26f),
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .clickable(enabled = !isSelected) {
                                latestSelect(circularIndex(safeSelected + slot, latestCount))
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        AppIcon(
                            packageName = game.packageName,
                            contentDescription = game.name,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(iconSize * 0.14f),
                        )
                    }
                    Spacer(Modifier.height(if (compact) 3.dp else 5.dp))
                    if (isSelected) {
                        Text(
                            text = game.name,
                            color = AxonixColors.Orange,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 10.sp else 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(nameMaxWidth),
                        )
                    } else {
                        Spacer(Modifier.height(nameBlock - if (compact) 3.dp else 5.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickShortcutSection(compact: Boolean, onOpenFeature: (ToolFeature) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
    ) {
        listOf(ToolFeature.FPS_BOOST, ToolFeature.CROSSHAIR, ToolFeature.SENSITIVITY).forEach { feature ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AxonixColors.CardSecondary)
                    .clickable { onOpenFeature(feature) }
                    .padding(
                        vertical = if (compact) 8.dp else 12.dp,
                        horizontal = 6.dp,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = feature.icon,
                    contentDescription = feature.label,
                    tint = AxonixColors.TextPrimary,
                    modifier = Modifier.size(if (compact) 18.dp else 22.dp),
                )
                Spacer(Modifier.height(if (compact) 3.dp else 6.dp))
                Text(
                    text = feature.label,
                    color = AxonixColors.TextPrimary,
                    fontWeight = FontWeight.Medium,
                    fontSize = if (compact) 11.sp else 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
