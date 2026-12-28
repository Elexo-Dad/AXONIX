package com.axonix.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Central color palette for Axonix.
 * Orange (#D05606) is the only accent color. Everything else is black, dark gray or white.
 */
object AxonixColors {
    val Orange = Color(0xFFD05606)
    val Background = Color(0xFF000000)
    val CardPrimary = Color(0xFF111111)
    val CardSecondary = Color(0xFF1A1A1A)
    val SurfaceRaised = Color(0xFF222222)
    val Border = Color(0xFF2A2A2A)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFCCCCCC)
    val TextMuted = Color(0xFFA0A0A0)
}

private val AxonixColorScheme = darkColorScheme(
    primary = AxonixColors.Orange,
    onPrimary = AxonixColors.TextPrimary,
    primaryContainer = AxonixColors.Orange,
    onPrimaryContainer = AxonixColors.TextPrimary,
    secondary = AxonixColors.SurfaceRaised,
    onSecondary = AxonixColors.TextPrimary,
    secondaryContainer = AxonixColors.SurfaceRaised,
    onSecondaryContainer = AxonixColors.TextPrimary,
    background = AxonixColors.Background,
    onBackground = AxonixColors.TextPrimary,
    surface = AxonixColors.CardPrimary,
    onSurface = AxonixColors.TextPrimary,
    surfaceVariant = AxonixColors.CardSecondary,
    onSurfaceVariant = AxonixColors.TextSecondary,
    outline = AxonixColors.Border,
    outlineVariant = AxonixColors.Border,
    error = AxonixColors.TextSecondary,
    onError = AxonixColors.TextPrimary,
    errorContainer = AxonixColors.CardSecondary,
    onErrorContainer = AxonixColors.TextPrimary,
)

@Composable
fun AxonixTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AxonixColorScheme,
        typography = Typography(),
        content = content,
    )
}
