package com.example.ui.theme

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
data class BadordExtendedColors(
    val isDark: Boolean,
    val border: Color,
    val borderStrong: Color,
    val subtleSurface: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val mastered: Color,
    val courtSurface: Color,
    val courtLine: Color,
    val courtZoneLabel: Color
)

private val DarkExtendedColors = BadordExtendedColors(
    isDark = true,
    border = DarkBorder,
    borderStrong = DarkBorderStrong,
    subtleSurface = DarkSurfaceVariant,
    textSecondary = DarkTextSecondary,
    textMuted = DarkTextMuted,
    accent = ElectricBlue,
    accentSoft = ElectricBlueDarkSoft,
    mastered = MasteredGreenDark,
    courtSurface = Color(0xFF0E0E11),
    courtLine = Color(0xFF3A3A40),
    courtZoneLabel = Color(0xFF71717A)
)

private val LightExtendedColors = BadordExtendedColors(
    isDark = false,
    border = LightBorder,
    borderStrong = LightBorderStrong,
    subtleSurface = LightSurfaceVariant,
    textSecondary = LightTextSecondary,
    textMuted = LightTextMuted,
    accent = ElectricBlue,
    accentSoft = ElectricBlueLightSoft,
    mastered = MasteredGreenLight,
    courtSurface = Color(0xFFFFFFFF),
    courtLine = Color(0xFFBFBFB8),
    courtZoneLabel = Color(0xFF71717A)
)

val LocalBadordColors = staticCompositionLocalOf { DarkExtendedColors }

private val BadordDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = OnElectricBlue,
    primaryContainer = ElectricBlueDarkSoft,
    onPrimaryContainer = DarkTextPrimary,
    secondary = DarkTextPrimary,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkTextPrimary,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorderStrong,
    error = DangerRedDark,
    onError = Color.White
)

private val BadordLightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = OnElectricBlue,
    primaryContainer = ElectricBlueLightSoft,
    onPrimaryContainer = LightTextPrimary,
    secondary = LightTextPrimary,
    onSecondary = LightBackground,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightTextPrimary,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorderStrong,
    error = DangerRedLight,
    onError = Color.White
)

val BadordShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun BadordTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BadordDarkColorScheme else BadordLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalBadordColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BadordTypography,
            shapes = BadordShapes,
            content = content
        )
    }
}

object BadordThemeExtras {
    val colors: BadordExtendedColors
        @Composable get() = LocalBadordColors.current
}
