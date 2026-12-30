package com.axonix.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.axonix.app.R

/**
 * Central Oxanium font family for the whole AXONIX application.
 *
 * The official Oxanium variable font covers all seven weights from 200 to 800,
 * so text never needs a network connection. Characters that Oxanium does not cover
 * (for example Bengali) fall back automatically to the Android system fonts such as
 * Noto Sans Bengali.
 */
@OptIn(ExperimentalTextApi::class)
object AxonixFonts {
    private fun wght(weight: Int): FontVariation.Settings =
        FontVariation.Settings(FontVariation.weight(weight))

    val Oxanium: FontFamily = FontFamily(
        Font(R.font.oxanium_variable, FontWeight.ExtraLight, variationSettings = wght(200)),
        Font(R.font.oxanium_variable, FontWeight.Light, variationSettings = wght(300)),
        Font(R.font.oxanium_variable, FontWeight.Normal, variationSettings = wght(400)),
        Font(R.font.oxanium_variable, FontWeight.Medium, variationSettings = wght(500)),
        Font(R.font.oxanium_variable, FontWeight.SemiBold, variationSettings = wght(600)),
        Font(R.font.oxanium_variable, FontWeight.Bold, variationSettings = wght(700)),
        Font(R.font.oxanium_variable, FontWeight.ExtraBold, variationSettings = wght(800)),
    )
}

/**
 * Central Oxanium text styles. Sizes are supplied by the caller so existing
 * layouts keep their exact dimensions.
 *
 * Oxanium has no native italic family. [HeroItalic] and [FeaturedTitle] use the
 * Compose synthetic oblique, which gives a subtle forward slant to selected hero
 * headings only. Ordinary text stays upright.
 */
object AxonixTextStyles {
    /** Hero titles: major screen titles, brand wordmarks, large headings. */
    val Hero = TextStyle(
        fontFamily = AxonixFonts.Oxanium,
        fontWeight = FontWeight.ExtraBold,
        fontSynthesis = FontSynthesis.All,
    )

    /** Futuristic forward-leaning display style for selected hero headings. */
    val HeroItalic = Hero.copy(
        fontStyle = FontStyle.Italic,
        fontSynthesis = FontSynthesis.Style,
    )

    /** Featured game and tool titles. */
    val FeaturedTitle = HeroItalic

    /** Section headings and card headings. */
    val SectionHeading = TextStyle(
        fontFamily = AxonixFonts.Oxanium,
        fontWeight = FontWeight.Bold,
        fontSynthesis = FontSynthesis.All,
    )

    /** Subsection headings. */
    val SubsectionHeading = TextStyle(
        fontFamily = AxonixFonts.Oxanium,
        fontWeight = FontWeight.SemiBold,
        fontSynthesis = FontSynthesis.All,
    )

    /** Primary buttons and selected navigation labels. */
    val Button = TextStyle(
        fontFamily = AxonixFonts.Oxanium,
        fontWeight = FontWeight.Bold,
        fontSynthesis = FontSynthesis.All,
    )

    /** Navigation labels and interactive controls. */
    val Navigation = TextStyle(
        fontFamily = AxonixFonts.Oxanium,
        fontWeight = FontWeight.SemiBold,
        fontSynthesis = FontSynthesis.All,
    )

    /** Body text: descriptions, supporting text, settings explanations. */
    val Body = TextStyle(
        fontFamily = AxonixFonts.Oxanium,
        fontWeight = FontWeight.Normal,
        fontSynthesis = FontSynthesis.All,
    )

    /** Emphasized body text and short labels. */
    val BodyMedium = TextStyle(
        fontFamily = AxonixFonts.Oxanium,
        fontWeight = FontWeight.Medium,
        fontSynthesis = FontSynthesis.All,
    )

    /** Numbers, counters, IDs, versions and other technical values. */
    val Technical = TextStyle(
        fontFamily = AxonixFonts.Oxanium,
        fontWeight = FontWeight.Medium,
        fontSynthesis = FontSynthesis.All,
    )

    /** Strong numeric values and status indicators. */
    val TechnicalStrong = TextStyle(
        fontFamily = AxonixFonts.Oxanium,
        fontWeight = FontWeight.Bold,
        fontSynthesis = FontSynthesis.All,
    )
}

private fun oxanium(
    weight: FontWeight,
    size: Int,
    lineHeight: Int,
    letterSpacing: Double = 0.0,
): TextStyle = TextStyle(
    fontFamily = AxonixFonts.Oxanium,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
    fontSynthesis = FontSynthesis.All,
)

/** Material 3 typography wired to Oxanium, so every Material component uses it too. */
val AxonixTypography = Typography(
    displayLarge = oxanium(FontWeight.ExtraBold, 57, 64, -0.25),
    displayMedium = oxanium(FontWeight.ExtraBold, 45, 52, 0.0),
    displaySmall = oxanium(FontWeight.ExtraBold, 36, 44, 0.0),
    headlineLarge = oxanium(FontWeight.Bold, 32, 40, 0.0),
    headlineMedium = oxanium(FontWeight.Bold, 28, 36, 0.0),
    headlineSmall = oxanium(FontWeight.Bold, 24, 32, 0.0),
    titleLarge = oxanium(FontWeight.Bold, 22, 28, 0.0),
    titleMedium = oxanium(FontWeight.SemiBold, 16, 24, 0.15),
    titleSmall = oxanium(FontWeight.SemiBold, 14, 20, 0.1),
    bodyLarge = oxanium(FontWeight.Normal, 16, 24, 0.15),
    bodyMedium = oxanium(FontWeight.Normal, 14, 20, 0.25),
    bodySmall = oxanium(FontWeight.Normal, 12, 16, 0.4),
    labelLarge = oxanium(FontWeight.SemiBold, 14, 20, 0.1),
    labelMedium = oxanium(FontWeight.SemiBold, 12, 16, 0.5),
    labelSmall = oxanium(FontWeight.Medium, 11, 16, 0.5),
)
