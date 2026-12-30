package com.axonix.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axonix.app.core.AppIconLoader
import com.axonix.app.ui.home.SquareIconButton
import com.axonix.app.ui.theme.AxonixColors
import com.axonix.app.ui.theme.AxonixTextStyles
import com.axonix.app.ui.theme.CyberBrushes
import com.axonix.app.ui.theme.CyberShapes

/** Shows the real application icon, or a neutral game icon while loading or when unavailable. */
@Composable
fun AppIcon(
    packageName: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = AxonixColors.TextSecondary,
) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(
        initialValue = AppIconLoader.cached(packageName),
        key1 = packageName,
    ) {
        if (value == null) value = AppIconLoader.load(context, packageName)
    }
    val current = bitmap
    if (current != null) {
        Image(
            bitmap = current,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Fit,
        )
    } else {
        Icon(
            imageVector = Icons.Outlined.SportsEsports,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier,
        )
    }
}

/** Full-width header for destination screens: back button, title and optional right-side actions. */
@Composable
fun ScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SquareIconButton(
            icon = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
            size = 38.dp,
            iconSize = 20.dp,
        )
        // Small orange edge marker ties every destination header to the AXONIX identity.
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(28.dp)
                .clip(CutCornerShape(topStart = 3.dp, bottomEnd = 3.dp))
                .background(AxonixColors.Orange),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = AxonixColors.TextPrimary,
                style = AxonixTextStyles.HeroItalic,
                fontSize = 19.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = AxonixColors.TextMuted,
                    style = AxonixTextStyles.Body,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        actions()
    }
}

/** Angular primary/secondary action button with metallic border and orange illumination. */
@Composable
fun AxonixButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = true,
    height: Dp = 42.dp,
    textSize: TextUnit = 13.sp,
) {
    val shape = CyberShapes.Button
    val highlighted = filled && enabled
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(
                if (highlighted) CyberBrushes.Orange else SolidColor(AxonixColors.SurfaceRaised),
            )
            .border(
                width = 1.dp,
                brush = if (highlighted) CyberBrushes.OrangeBevel else CyberBrushes.Metallic,
                shape = shape,
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (enabled) AxonixColors.TextPrimary else AxonixColors.TextMuted,
            style = AxonixTextStyles.Button,
            fontSize = textSize,
            maxLines = 1,
        )
    }
}

@Composable
fun EmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.SportsEsports,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val shape = CutCornerShape(topStart = 14.dp, topEnd = 4.dp, bottomEnd = 14.dp, bottomStart = 4.dp)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(shape)
                .background(AxonixColors.SurfaceRaised)
                .border(1.dp, CyberBrushes.Metallic, shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AxonixColors.Orange,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            color = AxonixColors.TextPrimary,
            style = AxonixTextStyles.SectionHeading,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = description,
            color = AxonixColors.TextMuted,
            style = AxonixTextStyles.Body,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 380.dp),
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(12.dp))
            AxonixButton(label = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun AxonixSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val shape = CyberShapes.PanelSmall
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AxonixColors.CardPrimary)
            .border(1.dp, CyberBrushes.Metallic, shape)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = AxonixColors.Silver,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = if (compact) 9.dp else 11.dp),
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    color = AxonixColors.TextMuted,
                    style = AxonixTextStyles.Body,
                    fontSize = 12.sp,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = AxonixTextStyles.BodyMedium.copy(
                    color = AxonixColors.TextPrimary,
                    fontSize = 12.sp,
                ),
                cursorBrush = SolidColor(AxonixColors.Orange),
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Clear search",
                tint = AxonixColors.Silver,
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onValueChange("") },
            )
        }
    }
}
