package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = SecBlue,
    onPrimary = Color.White,
    primaryContainer = SecBlueContainer,
    onPrimaryContainer = SecBlueDark,
    secondary = SecAmber,
    onSecondary = Color.White,
    secondaryContainer = SecAmberBg,
    onSecondaryContainer = SecAmberDeep,
    tertiary = SecGreen,
    onTertiary = Color.White,
    tertiaryContainer = SecGreenBg,
    onTertiaryContainer = SecGreen,
    error = SecRed,
    onError = Color.White,
    errorContainer = SecRedBg,
    onErrorContainer = SecRedDeep,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = LightOutline.copy(alpha = 0.6f),
)

private val DarkColorScheme = darkColorScheme(
    primary = SecBlueLight,
    onPrimary = Color(0xFF061B3A),
    primaryContainer = SecBlueContainerDark,
    onPrimaryContainer = Color(0xFFD1E4FF),
    secondary = SecAmberLight,
    onSecondary = Color(0xFF2B1900),
    secondaryContainer = SecAmberBgDark,
    onSecondaryContainer = SecAmberLight,
    tertiary = Color(0xFF4ADE80),
    onTertiary = Color(0xFF052E16),
    tertiaryContainer = SecGreenBgDark,
    onTertiaryContainer = Color(0xFF86EFAC),
    error = Color(0xFFFF6B7D),
    onError = Color(0xFF3E0511),
    errorContainer = SecRedBgDark,
    onErrorContainer = Color(0xFFFFB3BC),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = DarkOutline.copy(alpha = 0.7f),
)

val SecGuardShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

data class SecGuardExtendedColors(
    val isDark: Boolean,
    val safeBg: Color,
    val safeFg: Color,
    val cautionBg: Color,
    val cautionFg: Color,
    val dangerBg: Color,
    val dangerFg: Color,
    val cardElevated: Color,
    val heroAmberStart: Color,
    val heroAmberEnd: Color,
    val heroRedStart: Color,
    val heroRedEnd: Color,
    val heroGreenStart: Color,
    val heroGreenEnd: Color,
)

private val LightExtendedColors = SecGuardExtendedColors(
    isDark = false,
    safeBg = SecGreenBg,
    safeFg = SecGreen,
    cautionBg = SecAmberBg,
    cautionFg = SecAmberDeep,
    dangerBg = SecRedBg,
    dangerFg = SecRed,
    cardElevated = Color.White,
    heroAmberStart = Color(0xFFF39C12),
    heroAmberEnd = Color(0xFFE07B08),
    heroRedStart = Color(0xFFE11D48),
    heroRedEnd = Color(0xFFB91C32),
    heroGreenStart = Color(0xFF16A34A),
    heroGreenEnd = Color(0xFF0D7A38),
)

private val DarkExtendedColors = SecGuardExtendedColors(
    isDark = true,
    safeBg = SecGreenBgDark,
    safeFg = Color(0xFF4ADE80),
    cautionBg = SecAmberBgDark,
    cautionFg = SecAmberLight,
    dangerBg = SecRedBgDark,
    dangerFg = Color(0xFFFF6B7D),
    cardElevated = Color(0xFF1A2332),
    heroAmberStart = Color(0xFFD9820B),
    heroAmberEnd = Color(0xFFB35F00),
    heroRedStart = Color(0xFFBE123C),
    heroRedEnd = Color(0xFF881337),
    heroGreenStart = Color(0xFF15803D),
    heroGreenEnd = Color(0xFF14532D),
)

val LocalSecGuardColors = staticCompositionLocalOf { LightExtendedColors }

val MaterialTheme.secColors: SecGuardExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalSecGuardColors.current

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun SecGuardTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    largeText: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colors = if (isDark) DarkColorScheme else LightColorScheme
    val extended = if (isDark) DarkExtendedColors else LightExtendedColors
    val typography = buildSecGuardTypography(scale = if (largeText) 1.15f else 1f)

    CompositionLocalProvider(LocalSecGuardColors provides extended) {
        MaterialTheme(
            colorScheme = colors,
            typography = typography,
            shapes = SecGuardShapes,
            content = content,
        )
    }
}
