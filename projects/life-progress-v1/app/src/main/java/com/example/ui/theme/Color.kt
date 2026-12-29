package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Core Brand Palette (specified design system)
val PrimaryLime = Color(0xFFD9ED92)
val SecondaryGreen = Color(0xFFB5E48C)
val AccentGreen = Color(0xFF76C893)
val DeepForestGreen = Color(0xFF2D6A4F)
val MidForestGreen = Color(0xFF40916C)

// Light Mode Neutrals
val LightBackground = Color(0xFFFFFFFF)
val LightCardSurface = Color(0xFFF7F9F4)
val LightCardSurfaceAlt = Color(0xFFF0F4EA)
val LightBorder = Color(0xFFE8EAE5)
val LightPrimaryText = Color(0xFF171717)
val LightSecondaryText = Color(0xFF737373)

// Dark Mode Neutrals
val DarkBackground = Color(0xFF111111)
val DarkCardSurface = Color(0xFF1D1D1D)
val DarkCardSurfaceAlt = Color(0xFF252822)
val DarkBorder = Color(0xFF2C2F29)
val DarkPrimaryText = Color(0xFFF5F6F3)
val DarkSecondaryText = Color(0xFFA0A39C)

// Semantic Status
val WarningAmber = Color(0xFFD97706)
val WarningAmberBgLight = Color(0xFFFEF3C7)
val WarningAmberBgDark = Color(0xFF3A280A)
val ErrorCrimson = Color(0xFFDC2626)
val ErrorCrimsonBgLight = Color(0xFFFEE2E2)
val ErrorCrimsonBgDark = Color(0xFF3B1515)

// Activity Chart & Timeline Palette (harmonious botanical & slate tones, crisp on light & dark)
val StudyLightColor = Color(0xFF52B788)      // Vibrant Study Green
val InstagramLightColor = Color(0xFFC5A82F)  // Warm Ochre Lime-Gold
val YouTubeLightColor = Color(0xFFE07A5F)    // Muted Terracotta Coral
val GamesLightColor = Color(0xFF3D9991)      // Crisp Sage Teal
val SleepLightColor = Color(0xFF5B7C99)      // Calm Dusk Slate Blue

val StudyDarkColor = Color(0xFF76C893)
val InstagramDarkColor = Color(0xFFD9ED92)
val YouTubeDarkColor = Color(0xFFEE8F75)
val GamesDarkColor = Color(0xFF56C2B7)
val SleepDarkColor = Color(0xFF7DA3C7)

// Heatmap 5-level green scale
val HeatmapLight0 = Color(0xFFEDF1E8)
val HeatmapLight1 = Color(0xFFD9ED92)
val HeatmapLight2 = Color(0xFFB5E48C)
val HeatmapLight3 = Color(0xFF76C893)
val HeatmapLight4 = Color(0xFF2D6A4F)

val HeatmapDark0 = Color(0xFF232620)
val HeatmapDark1 = Color(0xFF3B4F2B)
val HeatmapDark2 = Color(0xFF527948)
val HeatmapDark3 = Color(0xFF76C893)
val HeatmapDark4 = Color(0xFFD9ED92)

@Immutable
data class ExtendedAppColors(
    val cardBackground: Color,
    val cardBackgroundAlt: Color,
    val border: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val deepAccent: Color,
    val studyColor: Color,
    val instagramColor: Color,
    val youtubeColor: Color,
    val videoGamesColor: Color,
    val sleepColor: Color,
    val unallocatedColor: Color,
    val warningText: Color,
    val warningContainer: Color,
    val errorText: Color,
    val errorContainer: Color,
    val heatmapLevels: List<Color>
)

val LightExtendedColors = ExtendedAppColors(
    cardBackground = LightCardSurface,
    cardBackgroundAlt = LightCardSurfaceAlt,
    border = LightBorder,
    primaryText = LightPrimaryText,
    secondaryText = LightSecondaryText,
    primaryAccent = PrimaryLime,
    secondaryAccent = SecondaryGreen,
    deepAccent = AccentGreen,
    studyColor = StudyLightColor,
    instagramColor = InstagramLightColor,
    youtubeColor = YouTubeLightColor,
    videoGamesColor = GamesLightColor,
    sleepColor = SleepLightColor,
    unallocatedColor = Color(0xFFEBECE7),
    warningText = WarningAmber,
    warningContainer = WarningAmberBgLight,
    errorText = ErrorCrimson,
    errorContainer = ErrorCrimsonBgLight,
    heatmapLevels = listOf(HeatmapLight0, HeatmapLight1, HeatmapLight2, HeatmapLight3, HeatmapLight4)
)

val DarkExtendedColors = ExtendedAppColors(
    cardBackground = DarkCardSurface,
    cardBackgroundAlt = DarkCardSurfaceAlt,
    border = DarkBorder,
    primaryText = DarkPrimaryText,
    secondaryText = DarkSecondaryText,
    primaryAccent = PrimaryLime,
    secondaryAccent = SecondaryGreen,
    deepAccent = AccentGreen,
    studyColor = StudyDarkColor,
    instagramColor = InstagramDarkColor,
    youtubeColor = YouTubeDarkColor,
    videoGamesColor = GamesDarkColor,
    sleepColor = SleepDarkColor,
    unallocatedColor = Color(0xFF282B26),
    warningText = Color(0xFFFBBF24),
    warningContainer = WarningAmberBgDark,
    errorText = Color(0xFFF87171),
    errorContainer = ErrorCrimsonBgDark,
    heatmapLevels = listOf(HeatmapDark0, HeatmapDark1, HeatmapDark2, HeatmapDark3, HeatmapDark4)
)

val LocalAppColors = staticCompositionLocalOf { LightExtendedColors }
