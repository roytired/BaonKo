package com.baonko.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.baonko.app.model.AppColorPalette

val LocalAnimationsEnabled = compositionLocalOf { true }

private val MoneyGreenDarkColorScheme = darkColorScheme(
    primary = primaryDark,
    onPrimary = onPrimaryDark,
    primaryContainer = primaryContainerDark,
    onPrimaryContainer = onPrimaryContainerDark,
    secondary = secondaryDark,
    onSecondary = onSecondaryDark,
    secondaryContainer = secondaryContainerDark,
    onSecondaryContainer = onSecondaryContainerDark,
    tertiary = tertiaryDark,
    onTertiary = onTertiaryDark,
    tertiaryContainer = tertiaryContainerDark,
    onTertiaryContainer = onTertiaryContainerDark,
    error = errorDark,
    onError = onErrorDark,
    errorContainer = errorContainerDark,
    onErrorContainer = onErrorContainerDark,
    background = backgroundDark,
    onBackground = onBackgroundDark,
    surface = surfaceDark,
    onSurface = onSurfaceDark,
    surfaceContainerLow = surfaceContainerLowDark,
    surfaceVariant = surfaceVariantDark,
    onSurfaceVariant = onSurfaceVariantDark
)

private val MoneyGreenLightColorScheme = lightColorScheme(
    primary = primaryLight,
    onPrimary = onPrimaryLight,
    primaryContainer = primaryContainerLight,
    onPrimaryContainer = onPrimaryContainerLight,
    secondary = secondaryLight,
    onSecondary = onSecondaryLight,
    secondaryContainer = secondaryContainerLight,
    onSecondaryContainer = onSecondaryContainerLight,
    tertiary = tertiaryLight,
    onTertiary = onTertiaryLight,
    tertiaryContainer = tertiaryContainerLight,
    onTertiaryContainer = onTertiaryContainerLight,
    error = errorLight,
    onError = onErrorLight,
    errorContainer = errorContainerLight,
    onErrorContainer = onErrorContainerLight,
    background = backgroundLight,
    onBackground = onBackgroundLight,
    surface = surfaceLight,
    onSurface = onSurfaceLight,
    surfaceContainerLow = surfaceContainerLowLight,
    surfaceVariant = surfaceVariantLight,
    onSurfaceVariant = onSurfaceVariantLight
)

private val OceanBlueDarkColorScheme = darkColorScheme(
    primary = oceanPrimaryDark,
    onPrimary = oceanOnPrimaryDark,
    primaryContainer = oceanPrimaryContainerDark,
    onPrimaryContainer = oceanOnPrimaryContainerDark,
    secondary = oceanSecondaryDark,
    onSecondary = oceanOnSecondaryDark,
    secondaryContainer = oceanSecondaryContainerDark,
    onSecondaryContainer = oceanOnSecondaryContainerDark,
    tertiary = oceanTertiaryDark,
    onTertiary = oceanOnTertiaryDark,
    tertiaryContainer = oceanTertiaryContainerDark,
    onTertiaryContainer = oceanOnTertiaryContainerDark,
    error = errorDark,
    onError = onErrorDark,
    errorContainer = errorContainerDark,
    onErrorContainer = onErrorContainerDark,
    background = oceanBackgroundDark,
    onBackground = oceanOnBackgroundDark,
    surface = oceanSurfaceDark,
    onSurface = oceanOnSurfaceDark,
    surfaceContainerLow = oceanSurfaceContainerLowDark,
    surfaceVariant = oceanSurfaceVariantDark,
    onSurfaceVariant = oceanOnSurfaceVariantDark
)

private val OceanBlueLightColorScheme = lightColorScheme(
    primary = oceanPrimaryLight,
    onPrimary = oceanOnPrimaryLight,
    primaryContainer = oceanPrimaryContainerLight,
    onPrimaryContainer = oceanOnPrimaryContainerLight,
    secondary = oceanSecondaryLight,
    onSecondary = oceanOnSecondaryLight,
    secondaryContainer = oceanSecondaryContainerLight,
    onSecondaryContainer = oceanOnSecondaryContainerLight,
    tertiary = oceanTertiaryLight,
    onTertiary = oceanOnTertiaryLight,
    tertiaryContainer = oceanTertiaryContainerLight,
    onTertiaryContainer = oceanOnTertiaryContainerLight,
    error = errorLight,
    onError = onErrorLight,
    errorContainer = errorContainerLight,
    onErrorContainer = onErrorContainerLight,
    background = oceanBackgroundLight,
    onBackground = oceanOnBackgroundLight,
    surface = oceanSurfaceLight,
    onSurface = oceanOnSurfaceLight,
    surfaceContainerLow = oceanSurfaceContainerLowLight,
    surfaceVariant = oceanSurfaceVariantLight,
    onSurfaceVariant = oceanOnSurfaceVariantLight
)

private val BerryPurpleDarkColorScheme = darkColorScheme(
    primary = berryPrimaryDark,
    onPrimary = berryOnPrimaryDark,
    primaryContainer = berryPrimaryContainerDark,
    onPrimaryContainer = berryOnPrimaryContainerDark,
    secondary = berrySecondaryDark,
    onSecondary = berryOnSecondaryDark,
    secondaryContainer = berrySecondaryContainerDark,
    onSecondaryContainer = berryOnSecondaryContainerDark,
    tertiary = berryTertiaryDark,
    onTertiary = berryOnTertiaryDark,
    tertiaryContainer = berryTertiaryContainerDark,
    onTertiaryContainer = berryOnTertiaryContainerDark,
    error = errorDark,
    onError = onErrorDark,
    errorContainer = errorContainerDark,
    onErrorContainer = onErrorContainerDark,
    background = berryBackgroundDark,
    onBackground = berryOnBackgroundDark,
    surface = berrySurfaceDark,
    onSurface = berryOnSurfaceDark,
    surfaceContainerLow = berrySurfaceContainerLowDark,
    surfaceVariant = berrySurfaceVariantDark,
    onSurfaceVariant = berryOnSurfaceVariantDark
)

private val BerryPurpleLightColorScheme = lightColorScheme(
    primary = berryPrimaryLight,
    onPrimary = berryOnPrimaryLight,
    primaryContainer = berryPrimaryContainerLight,
    onPrimaryContainer = berryOnPrimaryContainerLight,
    secondary = berrySecondaryLight,
    onSecondary = berryOnSecondaryLight,
    secondaryContainer = berrySecondaryContainerLight,
    onSecondaryContainer = berryOnSecondaryContainerLight,
    tertiary = berryTertiaryLight,
    onTertiary = berryOnTertiaryLight,
    tertiaryContainer = berryTertiaryContainerLight,
    onTertiaryContainer = berryOnTertiaryContainerLight,
    error = errorLight,
    onError = onErrorLight,
    errorContainer = errorContainerLight,
    onErrorContainer = onErrorContainerLight,
    background = berryBackgroundLight,
    onBackground = berryOnBackgroundLight,
    surface = berrySurfaceLight,
    onSurface = berryOnSurfaceLight,
    surfaceContainerLow = berrySurfaceContainerLowLight,
    surfaceVariant = berrySurfaceVariantLight,
    onSurfaceVariant = berryOnSurfaceVariantLight
)

private val SunsetAmberDarkColorScheme = darkColorScheme(
    primary = amberPrimaryDark,
    onPrimary = amberOnPrimaryDark,
    primaryContainer = amberPrimaryContainerDark,
    onPrimaryContainer = amberOnPrimaryContainerDark,
    secondary = amberSecondaryDark,
    onSecondary = amberOnSecondaryDark,
    secondaryContainer = amberSecondaryContainerDark,
    onSecondaryContainer = amberOnSecondaryContainerDark,
    tertiary = amberTertiaryDark,
    onTertiary = amberOnTertiaryDark,
    tertiaryContainer = amberTertiaryContainerDark,
    onTertiaryContainer = amberOnTertiaryContainerDark,
    error = errorDark,
    onError = onErrorDark,
    errorContainer = errorContainerDark,
    onErrorContainer = onErrorContainerDark,
    background = amberBackgroundDark,
    onBackground = amberOnBackgroundDark,
    surface = amberSurfaceDark,
    onSurface = amberOnSurfaceDark,
    surfaceContainerLow = amberSurfaceContainerLowDark,
    surfaceVariant = amberSurfaceVariantDark,
    onSurfaceVariant = amberOnSurfaceVariantDark
)

private val SunsetAmberLightColorScheme = lightColorScheme(
    primary = amberPrimaryLight,
    onPrimary = amberOnPrimaryLight,
    primaryContainer = amberPrimaryContainerLight,
    onPrimaryContainer = amberOnPrimaryContainerLight,
    secondary = amberSecondaryLight,
    onSecondary = amberOnSecondaryLight,
    secondaryContainer = amberSecondaryContainerLight,
    onSecondaryContainer = amberOnSecondaryContainerLight,
    tertiary = amberTertiaryLight,
    onTertiary = amberOnTertiaryLight,
    tertiaryContainer = amberTertiaryContainerLight,
    onTertiaryContainer = amberOnTertiaryContainerLight,
    error = errorLight,
    onError = onErrorLight,
    errorContainer = errorContainerLight,
    onErrorContainer = onErrorContainerLight,
    background = amberBackgroundLight,
    onBackground = amberOnBackgroundLight,
    surface = amberSurfaceLight,
    onSurface = amberOnSurfaceLight,
    surfaceContainerLow = amberSurfaceContainerLowLight,
    surfaceVariant = amberSurfaceVariantLight,
    onSurfaceVariant = amberOnSurfaceVariantLight
)

private val NeutralSlateDarkColorScheme = darkColorScheme(
    primary = slatePrimaryDark,
    onPrimary = slateOnPrimaryDark,
    primaryContainer = slatePrimaryContainerDark,
    onPrimaryContainer = slateOnPrimaryContainerDark,
    secondary = slateSecondaryDark,
    onSecondary = slateOnSecondaryDark,
    secondaryContainer = slateSecondaryContainerDark,
    onSecondaryContainer = slateOnSecondaryContainerDark,
    tertiary = slateTertiaryDark,
    onTertiary = slateOnTertiaryDark,
    tertiaryContainer = slateTertiaryContainerDark,
    onTertiaryContainer = slateOnTertiaryContainerDark,
    error = errorDark,
    onError = onErrorDark,
    errorContainer = errorContainerDark,
    onErrorContainer = onErrorContainerDark,
    background = slateBackgroundDark,
    onBackground = slateOnBackgroundDark,
    surface = slateSurfaceDark,
    onSurface = slateOnSurfaceDark,
    surfaceContainerLow = slateSurfaceContainerLowDark,
    surfaceVariant = slateSurfaceVariantDark,
    onSurfaceVariant = slateOnSurfaceVariantDark
)

private val NeutralSlateLightColorScheme = lightColorScheme(
    primary = slatePrimaryLight,
    onPrimary = slateOnPrimaryLight,
    primaryContainer = slatePrimaryContainerLight,
    onPrimaryContainer = slateOnPrimaryContainerLight,
    secondary = slateSecondaryLight,
    onSecondary = slateOnSecondaryLight,
    secondaryContainer = slateSecondaryContainerLight,
    onSecondaryContainer = slateOnSecondaryContainerLight,
    tertiary = slateTertiaryLight,
    onTertiary = slateOnTertiaryLight,
    tertiaryContainer = slateTertiaryContainerLight,
    onTertiaryContainer = slateOnTertiaryContainerLight,
    error = errorLight,
    onError = onErrorLight,
    errorContainer = errorContainerLight,
    onErrorContainer = onErrorContainerLight,
    background = slateBackgroundLight,
    onBackground = slateOnBackgroundLight,
    surface = slateSurfaceLight,
    onSurface = slateOnSurfaceLight,
    surfaceContainerLow = slateSurfaceContainerLowLight,
    surfaceVariant = slateSurfaceVariantLight,
    onSurfaceVariant = slateOnSurfaceVariantLight
)

fun colorSchemeFor(palette: AppColorPalette, darkTheme: Boolean): ColorScheme = when (palette) {
    AppColorPalette.MONEY_GREEN -> if (darkTheme) MoneyGreenDarkColorScheme else MoneyGreenLightColorScheme
    AppColorPalette.OCEAN_BLUE -> if (darkTheme) OceanBlueDarkColorScheme else OceanBlueLightColorScheme
    AppColorPalette.BERRY_PURPLE -> if (darkTheme) BerryPurpleDarkColorScheme else BerryPurpleLightColorScheme
    AppColorPalette.SUNSET_AMBER -> if (darkTheme) SunsetAmberDarkColorScheme else SunsetAmberLightColorScheme
    AppColorPalette.NEUTRAL_SLATE -> if (darkTheme) NeutralSlateDarkColorScheme else NeutralSlateLightColorScheme
}

data class PaletteSwatchColors(
    val primary: Color,
    val container: Color,
    val onPrimary: Color
)

/**
 * Returns the primary, container, and onPrimary preview colors for rendering a palette swatch in Settings.
 */
fun paletteSwatchColors(palette: AppColorPalette, darkTheme: Boolean): PaletteSwatchColors {
    val scheme = colorSchemeFor(palette, darkTheme)
    return PaletteSwatchColors(
        primary = scheme.primary,
        container = scheme.primaryContainer,
        onPrimary = scheme.onPrimary
    )
}

@Composable
fun BaonKoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorPalette: AppColorPalette = AppColorPalette.MONEY_GREEN,
    dynamicColor: Boolean = false,
    animationsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> colorSchemeFor(colorPalette, darkTheme)
    }

    CompositionLocalProvider(LocalAnimationsEnabled provides animationsEnabled) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
