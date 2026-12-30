package com.axonix.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Central color palette for AXONIX.
 * Orange (#FF6A00) is the primary brand accent, silver (#BFC3C8) is the secondary accent.
 * Everything else is black or layered dark gray. Green is used only for a real Shizuku connection.
 */
object AxonixColors {
    val Orange = Color(0xFFFF6A00)
    val Silver = Color(0xFFBFC3C8)

    val Background = Color(0xFF080808)
    val CardPrimary = Color(0xFF111111)
    val CardSecondary = Color(0xFF191919)
    val SurfaceRaised = Color(0xFF202020)

    /** Metallic border color. */
    val Border = Color(0xFF73777C)

    /** Subtle separator and inner border color. */
    val BorderSubtle = Color(0xFF34383D)

    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFBFC3C8)
    val TextMuted = Color(0xFF8A8F95)

    /** Used only when the real Shizuku connection state is CONNECTED. */
    val ShizukuGreen = Color(0xFF4CAF50)
}

private val AxonixColorScheme = darkColorScheme(
    primary = AxonixColors.Orange,
    onPrimary = AxonixColors.TextPrimary,
    primaryContainer = AxonixColors.Orange,
    onPrimaryContainer = AxonixColors.TextPrimary,
    secondary = AxonixColors.Silver,
    onSecondary = AxonixColors.CardPrimary,
    secondaryContainer = AxonixColors.SurfaceRaised,
    onSecondaryContainer = AxonixColors.TextPrimary,
    background = AxonixColors.Background,
    onBackground = AxonixColors.TextPrimary,
    surface = AxonixColors.CardPrimary,
    onSurface = AxonixColors.TextPrimary,
    surfaceVariant = AxonixColors.CardSecondary,
    onSurfaceVariant = AxonixColors.TextSecondary,
    outline = AxonixColors.Border,
    outlineVariant = AxonixColors.BorderSubtle,
    error = AxonixColors.TextSecondary,
    onError = AxonixColors.CardPrimary,
    errorContainer = AxonixColors.CardSecondary,
    onErrorContainer = AxonixColors.TextPrimary,
)

@Composable
fun AxonixTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AxonixColorScheme,
        typography = AxonixTypography,
        content = content,
    )
}
