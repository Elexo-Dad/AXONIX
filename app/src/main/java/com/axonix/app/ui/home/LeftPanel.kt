package com.axonix.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axonix.app.ui.components.AxonixSearchField
import com.axonix.app.ui.theme.AxonixColors
import com.axonix.app.ui.theme.AxonixTextStyles
import com.axonix.app.ui.theme.CyberBrushes
import com.axonix.app.ui.theme.CyberShapes

private data class NavItem(val label: String, val icon: ImageVector)

private val navigationItems = listOf(
    NavItem("Home", Icons.Outlined.Home),
    NavItem("My Games", Icons.Outlined.SportsEsports),
    NavItem("Macro", Icons.Outlined.Tune),
    NavItem("Tools", Icons.Outlined.Build),
    NavItem("Downloads", Icons.Outlined.Download),
)

/** Home is selected while the dashboard is visible. */
private const val SELECTED_NAV_ITEM = "Home"

@Composable
fun LeftPanel(
    modifier: Modifier = Modifier,
    compact: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onHome: () -> Unit,
    onOpenMyGames: () -> Unit,
    onOpenMacro: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAccount: () -> Unit,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
    ) {
        BrandHeader(onClick = onHome)
        ProfileCard(compact = compact, onClick = onOpenAccount)
        AxonixSearchField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = "Search games...",
            compact = compact,
        )
        NavigationMenu(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            compact = compact,
            onHome = onHome,
            onOpenMyGames = onOpenMyGames,
            onOpenMacro = onOpenMacro,
            onOpenTools = onOpenTools,
            onOpenDownloads = onOpenDownloads,
        )
    }
}

@Composable
private fun BrandHeader(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CyberShapes.Chip)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Angular orange brand slash.
        Box(
            modifier = Modifier
                .width(5.dp)
                .height(24.dp)
                .clip(CutCornerShape(topStart = 4.dp, bottomEnd = 4.dp))
                .background(CyberBrushes.Orange),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "AXONIX",
            color = AxonixColors.TextPrimary,
            style = AxonixTextStyles.HeroItalic,
            fontSize = 22.sp,
            letterSpacing = 3.sp,
            maxLines = 1,
        )
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CutCornerShape(topStart = 3.dp, bottomEnd = 3.dp))
                .background(AxonixColors.Orange),
        )
    }
}

@Composable
private fun ProfileCard(compact: Boolean, onClick: () -> Unit) {
    val avatarSize = if (compact) 34.dp else 40.dp
    val avatarShape = CutCornerShape(topStart = 11.dp, topEnd = 3.dp, bottomEnd = 11.dp, bottomStart = 3.dp)
    val chevronShape = CyberShapes.Chip

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CyberShapes.panel(16.dp))
            .clickable(onClick = onClick),
    ) {
        PanelCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            contentPadding = if (compact) 8.dp else 10.dp,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(avatarSize)
                        .clip(avatarShape)
                        .background(AxonixColors.SurfaceRaised)
                        .border(1.dp, CyberBrushes.Metallic, avatarShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = "Avatar",
                        tint = AxonixColors.Silver,
                        modifier = Modifier.size(if (compact) 18.dp else 22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Guest User",
                        color = AxonixColors.TextPrimary,
                        style = AxonixTextStyles.SectionHeading,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "ID: 100001",
                        color = AxonixColors.TextMuted,
                        style = AxonixTextStyles.Technical,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(chevronShape)
                        .background(CyberBrushes.Orange)
                        .border(1.dp, CyberBrushes.OrangeBevel, chevronShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = "Open account",
                        tint = AxonixColors.TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NavigationMenu(
    modifier: Modifier = Modifier,
    compact: Boolean,
    onHome: () -> Unit,
    onOpenMyGames: () -> Unit,
    onOpenMacro: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenDownloads: () -> Unit,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
    ) {
        navigationItems.forEach { item ->
            val selected = item.label == SELECTED_NAV_ITEM
            val onClick: () -> Unit = when (item.label) {
                "Home" -> onHome
                "My Games" -> onOpenMyGames
                "Macro" -> onOpenMacro
                "Tools" -> onOpenTools
                "Downloads" -> onOpenDownloads
                else -> onHome
            }
            val shape = CyberShapes.Tile
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (selected) AxonixColors.SurfaceRaised else AxonixColors.CardPrimary)
                    .then(
                        if (selected) {
                            Modifier.border(1.dp, AxonixColors.Orange, shape)
                        } else {
                            Modifier.border(1.dp, CyberBrushes.Metallic, shape)
                        },
                    )
                    .clickable(onClick = onClick),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selected) {
                    // Illuminated orange edge bar marks the active destination.
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(AxonixColors.Orange),
                    )
                    Spacer(Modifier.width(7.dp))
                } else {
                    Spacer(Modifier.width(10.dp))
                }
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    tint = if (selected) AxonixColors.Orange else AxonixColors.Silver,
                    modifier = Modifier.size(if (compact) 17.dp else 19.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = item.label,
                    color = if (selected) AxonixColors.TextPrimary else AxonixColors.TextSecondary,
                    fontSize = 12.sp,
                    style = AxonixTextStyles.Navigation.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
