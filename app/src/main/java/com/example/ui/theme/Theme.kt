package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class MonoPalette(
    val isDark: Boolean,
    val background: Color,
    val primarySurface: Color,
    val secondarySurface: Color,
    val elevatedSurface: Color,
    val border: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val disabledText: Color,
    val accent: Color,
    val accentBright: Color,
    val accentContainer: Color,
    val onAccent: Color,
)

private val DarkMonoPalette = MonoPalette(
    isDark = true,
    background = DarkBackground,
    primarySurface = DarkPrimarySurface,
    secondarySurface = DarkSecondarySurface,
    elevatedSurface = DarkElevatedSurface,
    border = DarkBorder,
    primaryText = DarkPrimaryText,
    secondaryText = DarkSecondaryText,
    disabledText = DarkDisabledText,
    accent = DarkLavenderAccent,
    accentBright = DarkLavenderBright,
    accentContainer = DarkLavenderContainer,
    onAccent = DarkOnLavender,
)

private val LightMonoPalette = MonoPalette(
    isDark = false,
    background = LightBackground,
    primarySurface = LightPrimarySurface,
    secondarySurface = LightSecondarySurface,
    elevatedSurface = LightElevatedSurface,
    border = LightBorder,
    primaryText = LightPrimaryText,
    secondaryText = LightSecondaryText,
    disabledText = LightDisabledText,
    accent = LightLavenderAccent,
    accentBright = LightLavenderBright,
    accentContainer = LightLavenderContainer,
    onAccent = LightOnLavender,
)

val LocalMonoPalette = staticCompositionLocalOf { DarkMonoPalette }

object MonoTheme {
    val colors: MonoPalette
        @Composable get() = LocalMonoPalette.current
}

private val MonoDarkColorScheme = darkColorScheme(
    primary = DarkLavenderAccent,
    onPrimary = DarkOnLavender,
    primaryContainer = DarkLavenderContainer,
    onPrimaryContainer = DarkLavenderBright,
    secondary = DarkSecondaryText,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSecondarySurface,
    onSecondaryContainer = DarkPrimaryText,
    tertiary = TintViolet,
    background = DarkBackground,
    onBackground = DarkPrimaryText,
    surface = DarkPrimarySurface,
    onSurface = DarkPrimaryText,
    surfaceVariant = DarkSecondarySurface,
    onSurfaceVariant = DarkSecondaryText,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkPrimarySurface,
    surfaceContainer = DarkSecondarySurface,
    surfaceContainerHigh = DarkElevatedSurface,
    surfaceContainerHighest = DarkElevatedSurface,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = TintCoral,
    onError = DarkBackground,
)

private val MonoLightColorScheme = lightColorScheme(
    primary = LightLavenderAccent,
    onPrimary = LightOnLavender,
    primaryContainer = LightLavenderContainer,
    onPrimaryContainer = LightLavenderAccent,
    secondary = LightSecondaryText,
    onSecondary = LightPrimarySurface,
    secondaryContainer = LightSecondarySurface,
    onSecondaryContainer = LightPrimaryText,
    tertiary = LightLavenderBright,
    background = LightBackground,
    onBackground = LightPrimaryText,
    surface = LightPrimarySurface,
    onSurface = LightPrimaryText,
    surfaceVariant = LightSecondarySurface,
    onSurfaceVariant = LightSecondaryText,
    surfaceContainerLowest = LightPrimarySurface,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightSecondarySurface,
    surfaceContainerHigh = LightElevatedSurface,
    surfaceContainerHighest = LightElevatedSurface,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = TintCoral,
    onError = LightPrimarySurface,
)

val MonoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

enum class AppThemeMode {
    DARK,
    LIGHT,
    SYSTEM,
}

@Composable
fun MonoSaveTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val useDarkTheme = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (useDarkTheme) DarkMonoPalette else LightMonoPalette
    val colorScheme = if (useDarkTheme) MonoDarkColorScheme else MonoLightColorScheme

    CompositionLocalProvider(LocalMonoPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MonoTypography,
            shapes = MonoShapes,
            content = content,
        )
    }
}
