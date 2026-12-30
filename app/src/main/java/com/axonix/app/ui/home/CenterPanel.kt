package com.axonix.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axonix.app.data.GameEntry
import com.axonix.app.ui.AxonixUiState
import com.axonix.app.ui.ToolFeature
import com.axonix.app.ui.components.AppIcon
import com.axonix.app.ui.theme.AxonixColors
import com.axonix.app.ui.theme.AxonixTextStyles
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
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

// Shortest signed circular distance from one index to another.
internal fun circularDelta(fromIndex: Int, toIndex: Int, count: Int): Int {
    if (count <= 0) return 0
    val forward = ((toIndex - fromIndex) % count + count) % count
    return if (forward > count / 2) forward - count else forward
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
    val mainText = if (connected) "Shizuku is connected." else "Shizuku: Not connected"
    val subtitleText = if (connected) " " else "some features may not work"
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
                .background(if (connected) Color(0xFF4CAF50) else AxonixColors.TextSecondary),
        )
        Column {
            Text(
                text = mainText,
                color = if (connected) Color(0xFF4CAF50) else AxonixColors.TextPrimary,
                style = AxonixTextStyles.BodyMedium,
                fontSize = if (compact) 11.sp else 12.sp,
                maxLines = 1,
            )
            Text(
                text = subtitleText,
                color = if (connected) Color.Transparent else AxonixColors.TextMuted,
                style = AxonixTextStyles.Body,
                fontSize = if (compact) 9.sp else 10.sp,
                maxLines = 1,
            )
        }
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
                    style = AxonixTextStyles.SectionHeading,
                    fontSize = if (compact) 9.sp else 10.sp,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                )
                if (allGames.isNotEmpty()) {
                    Text(
                        text = if (allGames.size == 1) "1 game" else "${allGames.size} games",
                        color = AxonixColors.TextMuted,
                        style = AxonixTextStyles.Technical,
                        fontSize = if (compact) 9.sp else 10.sp,
                        maxLines = 1,
                    )
                }
            }
            if (allGames.isNotEmpty()) {
                Text(
                    text = "Manage",
                    color = AxonixColors.TextSecondary,
                    style = AxonixTextStyles.Navigation,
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
                        style = AxonixTextStyles.Body,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    )
                }

                else -> {
                    // Keep the selected game inside the displayed list so the border, the name
                    // and the Start Game action all point at the same game.
                    LaunchedEffect(visibleGames, selectedPackage) {
                        if (visibleGames.none { it.packageName == selectedPackage }) {
                            onSelectGame(visibleGames.first().packageName)
                        }
                    }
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
                style = AxonixTextStyles.Body,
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
                style = AxonixTextStyles.Button,
                fontSize = if (compact) 13.sp else 15.sp,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Choose installed apps to add",
            color = AxonixColors.TextMuted,
            style = AxonixTextStyles.Body,
            fontSize = if (compact) 9.sp else 10.sp,
            maxLines = 1,
        )
    }
}

/**
 * Infinite horizontal game carousel.
 *
 * HorizontalPager holds a large virtual page range. Each page maps to a game by
 * [circularIndex], so the list is never duplicated and the loop has no reset or jump.
 * The orange selection frame is a fixed overlay in the middle of the viewport. It is not
 * part of any game card, so it never moves with the pager. The nearest page to the
 * viewport center drives the name and the card highlight, and the settled page commits
 * the selection to the app state.
 */
@Composable
private fun GameCarousel(
    games: List<GameEntry>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    compact: Boolean,
) {
    if (games.isEmpty()) return
    val safeSelected = selectedIndex.coerceIn(0, games.lastIndex)
    // A new list (add, remove, search) starts a fresh pager at the selected game.
    key(games) {
        GameCarouselPager(
            games = games,
            selectedIndex = safeSelected,
            onSelectIndex = onSelectIndex,
            compact = compact,
        )
    }
}

@Composable
private fun GameCarouselPager(
    games: List<GameEntry>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    compact: Boolean,
) {
    val count = games.size
    val nameBlock = if (compact) 16.dp else 20.dp
    val scope = rememberCoroutineScope()
    val latestSelectedState = rememberUpdatedState(selectedIndex)
    val latestSelectState = rememberUpdatedState(onSelectIndex)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
    ) {
        val itemStep = maxWidth * 0.255f
        val iconAreaHeight = (maxHeight - nameBlock).coerceAtLeast(32.dp)
        val selectedSize = minOf(maxWidth * 0.20f, iconAreaHeight - 4.dp).coerceAtLeast(32.dp)
        val nameMaxWidth = maxWidth * 0.42f

        // Start in the middle of the virtual range, aligned to the selected game.
        val initialPage = remember {
            if (count == 1) {
                0
            } else {
                val middle = Int.MAX_VALUE / 2
                val aligned = middle - circularIndex(middle, count)
                aligned + circularIndex(latestSelectedState.value, count)
            }
        }
        val pagerState = rememberPagerState(
            initialPage = initialPage,
            pageCount = { if (count == 1) 1 else Int.MAX_VALUE },
        )

        // The page closest to the viewport center. This is the game inside the fixed frame.
        val centeredPage by remember(pagerState) {
            derivedStateOf {
                (pagerState.currentPage + pagerState.currentPageOffsetFraction).roundToInt()
            }
        }

        // The settled page is the committed selection. Push it to the repository once it settles.
        LaunchedEffect(pagerState, count) {
            snapshotFlow { pagerState.settledPage }
                .distinctUntilChanged()
                .collect { page ->
                    val gameIndex = circularIndex(page, count)
                    if (gameIndex != latestSelectedState.value) {
                        latestSelectState.value(gameIndex)
                    }
                }
        }

        // An external selection (for example a tap in Recent) moves along the shortest path.
        // animateScrollToPage also cancels any running fling, so the tap always wins.
        LaunchedEffect(pagerState, count, selectedIndex) {
            val targetIndex = circularIndex(selectedIndex, count)
            val shownIndex = circularIndex(pagerState.settledPage, count)
            if (targetIndex == shownIndex) return@LaunchedEffect
            val delta = circularDelta(shownIndex, targetIndex, count)
            if (delta == 0) return@LaunchedEffect
            pagerState.animateScrollToPage(pagerState.settledPage + delta)
        }

        // The carousel is fully manual: it never moves unless the user swipes or taps.
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(iconAreaHeight)
                .align(Alignment.TopCenter),
            pageSize = PageSize.Fixed(itemStep),
            contentPadding = PaddingValues(horizontal = (maxWidth - itemStep) / 2),
            pageSpacing = 0.dp,
            beyondViewportPageCount = 3,
            userScrollEnabled = count > 1,
            flingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                pagerSnapDistance = PagerSnapDistance.atMost(1),
            ),
        ) { page ->
            val game = games[circularIndex(page, count)]
            val isSelected = page == centeredPage
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(selectedSize)
                        .graphicsLayer {
                            val distance = abs((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                            val scale = when {
                                distance <= 1f -> 1f - 0.24f * distance
                                distance <= 2f -> 0.76f - 0.14f * (distance - 1f)
                                else -> 0.62f
                            }
                            scaleX = scale
                            scaleY = scale
                            alpha = when {
                                distance <= 1f -> 1f - 0.4f * distance
                                distance <= 2f -> 0.6f - 0.3f * (distance - 1f)
                                else -> 0.3f
                            }
                        }
                        .clip(RoundedCornerShape(selectedSize * 0.26f))
                        .background(if (isSelected) AxonixColors.SurfaceRaised else AxonixColors.CardPrimary)
                        .clickable(enabled = count > 1 && !isSelected) {
                            scope.launch { pagerState.animateScrollToPage(page) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        packageName = game.packageName,
                        contentDescription = game.name,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(selectedSize * 0.14f),
                    )
                }
            }
        }

        // Fixed selection frame. It belongs to the viewport, not to any game card, so it stays
        // at the exact horizontal center while the pager scrolls underneath. It has no pointer
        // input, so it never blocks swipes.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(iconAreaHeight),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(selectedSize)
                    .border(
                        width = 2.dp,
                        color = AxonixColors.Orange,
                        shape = RoundedCornerShape(selectedSize * 0.26f),
                    ),
            )
        }

        // The name comes from the game inside the fixed frame.
        val selectedName = games[circularIndex(centeredPage, count)].name
        Text(
            text = selectedName,
            color = AxonixColors.Orange,
            style = AxonixTextStyles.FeaturedTitle,
            fontSize = if (compact) 10.sp else 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(nameMaxWidth)
                .height(nameBlock),
        )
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
                    style = AxonixTextStyles.Navigation,
                    fontSize = if (compact) 11.sp else 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
