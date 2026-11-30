package com.example.foodomer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.MaterialTheme
import androidx.compose.material.darkColors
import androidx.compose.material.lightColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class FoodomerExtendedColors(
    val surfaceVariant: Color,
    val cardBorder: Color,
    val cardAccent: Color,
    val cardAccentBorder: Color,
    val textSecondary: Color,
    val divider: Color,
    val bottomBarContainer: Color,
    val bottomBarBorder: Color,
    val bottomBarActivePill: Color,
    val bottomBarInactive: Color,
    val bottomBarContent: Color,
    val ctaGradientStart: Color,
    val ctaGradientEnd: Color,
    val success: Color
)

private val LightExtendedColors = FoodomerExtendedColors(
    surfaceVariant = SurfaceVariantLight,
    cardBorder = CardBorderLight,
    cardAccent = CardAccentLight,
    cardAccentBorder = CardAccentBorderLight,
    textSecondary = TextSecondaryLight,
    divider = DividerLight,
    bottomBarContainer = BottomBarContainerLight,
    bottomBarBorder = BottomBarBorderLight,
    bottomBarActivePill = BottomBarActivePillLight,
    bottomBarInactive = BottomBarInactiveLight,
    bottomBarContent = BlackPrimary,
    ctaGradientStart = CtaGradientStartLight,
    ctaGradientEnd = CtaGradientEndLight,
    success = SuccessGreen
)

private val DarkExtendedColors = FoodomerExtendedColors(
    surfaceVariant = SurfaceVariantDark,
    cardBorder = CardBorderDark,
    cardAccent = CardAccentDark,
    cardAccentBorder = CardAccentBorderDark,
    textSecondary = TextSecondaryDark,
    divider = DividerDark,
    bottomBarContainer = BottomBarContainerDark,
    bottomBarBorder = BottomBarBorderDark,
    bottomBarActivePill = BottomBarActivePillDark,
    bottomBarInactive = BottomBarInactiveDark,
    bottomBarContent = TextPrimaryDark,
    ctaGradientStart = CtaGradientStartDark,
    ctaGradientEnd = CtaGradientEndDark,
    success = SuccessGreenDark
)

val LocalFoodomerColors = staticCompositionLocalOf { LightExtendedColors }

private val DarkColorPalette = darkColors(
    primary = OrangePrimaryDark,
    primaryVariant = OrangeDarkDark,
    secondary = OrangeSoftDark,
    secondaryVariant = OrangeSoftDark,
    background = WarmBackgroundDark,
    surface = WarmSurfaceDark,
    error = ErrorRedDark,
    onPrimary = Color.White,
    onSecondary = BlackPrimary,
    onBackground = TextPrimaryDark,
    onSurface = TextPrimaryDark,
    onError = BlackPrimary
)

private val LightColorPalette = lightColors(
    primary = OrangePrimary,
    primaryVariant = OrangeDark,
    secondary = OrangeSoft,
    secondaryVariant = OrangeSoft,
    background = WarmBackgroundLight,
    surface = WarmSurfaceLight,
    error = ErrorRed,
    onPrimary = Color.White,
    onSecondary = BlackPrimary,
    onBackground = BlackPrimary,
    onSurface = BlackPrimary,
    onError = Color.White
)

object FoodomerThemeTokens {
    val colors: FoodomerExtendedColors
        @Composable
        get() = LocalFoodomerColors.current
}

@Composable
fun FoodomerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColorPalette else LightColorPalette
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalFoodomerColors provides extendedColors) {
        MaterialTheme(
            colors = colors,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}
