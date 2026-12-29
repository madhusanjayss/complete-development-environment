package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.ThemePreference

private val LightColorScheme = lightColorScheme(
    primary = AccentGreen,
    onPrimary = LightPrimaryText,
    primaryContainer = PrimaryLime,
    onPrimaryContainer = LightPrimaryText,
    secondary = SecondaryGreen,
    onSecondary = LightPrimaryText,
    secondaryContainer = LightCardSurfaceAlt,
    onSecondaryContainer = LightPrimaryText,
    tertiary = DeepForestGreen,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightPrimaryText,
    surface = LightBackground,
    onSurface = LightPrimaryText,
    surfaceVariant = LightCardSurface,
    onSurfaceVariant = LightSecondaryText,
    surfaceContainerLowest = LightBackground,
    surfaceContainerLow = LightCardSurface,
    surfaceContainer = LightCardSurface,
    surfaceContainerHigh = LightCardSurfaceAlt,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorCrimsonBgLight,
    onErrorContainer = ErrorCrimson
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryLime,
    onPrimary = LightPrimaryText,
    primaryContainer = PrimaryLime,
    onPrimaryContainer = LightPrimaryText,
    secondary = SecondaryGreen,
    onSecondary = LightPrimaryText,
    secondaryContainer = DarkCardSurfaceAlt,
    onSecondaryContainer = DarkPrimaryText,
    tertiary = AccentGreen,
    onTertiary = LightPrimaryText,
    background = DarkBackground,
    onBackground = DarkPrimaryText,
    surface = DarkBackground,
    onSurface = DarkPrimaryText,
    surfaceVariant = DarkCardSurface,
    onSurfaceVariant = DarkSecondaryText,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkCardSurface,
    surfaceContainer = DarkCardSurface,
    surfaceContainerHigh = DarkCardSurfaceAlt,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = Color(0xFFF87171),
    onError = Color(0xFF2B0B0B),
    errorContainer = ErrorCrimsonBgDark,
    onErrorContainer = Color(0xFFFCA5A5)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun LifeProgressTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalAppColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

object AppTheme {
    val colors: ExtendedAppColors
        @Composable
        get() = LocalAppColors.current
}
