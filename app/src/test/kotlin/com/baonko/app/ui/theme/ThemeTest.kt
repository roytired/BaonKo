package com.baonko.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.baonko.app.model.AppColorPalette
import kotlin.math.max
import kotlin.math.min
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {

    @Test
    fun allPalettes_haveDistinctPrimariesDistinctSurfaceContainersAndAccessibleContrast() {
        val lightPrimaries = mutableSetOf<Color>()
        val darkPrimaries = mutableSetOf<Color>()

        AppColorPalette.entries.forEach { palette ->
            listOf(false, true).forEach { darkTheme ->
                val scheme = colorSchemeFor(palette, darkTheme)
                val swatch = paletteSwatchColors(palette, darkTheme)

                assertNotEquals(
                    "surfaceContainerLow must differ from surface for $palette (dark=$darkTheme)",
                    scheme.surface,
                    scheme.surfaceContainerLow
                )
                assertEquals(scheme.primary, swatch.primary)
                assertEquals(scheme.primaryContainer, swatch.container)
                assertEquals(scheme.onPrimary, swatch.onPrimary)

                assertTrue(
                    "Swatch checkmark contrast failed for $palette (dark=$darkTheme)",
                    contrastRatio(swatch.onPrimary, swatch.primary) >= 4.5
                )
                assertTrue(
                    "onPrimaryContainer contrast failed for $palette (dark=$darkTheme)",
                    contrastRatio(scheme.onPrimaryContainer, scheme.primaryContainer) >= 4.5
                )
                assertTrue(
                    "onErrorContainer contrast failed for $palette (dark=$darkTheme)",
                    contrastRatio(scheme.onErrorContainer, scheme.errorContainer) >= 4.5
                )

                if (darkTheme) {
                    darkPrimaries += scheme.primary
                } else {
                    lightPrimaries += scheme.primary
                }
            }
        }

        assertEquals(AppColorPalette.entries.size, lightPrimaries.size)
        assertEquals(AppColorPalette.entries.size, darkPrimaries.size)
    }

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val fgLum = foreground.luminance().toDouble()
        val bgLum = background.luminance().toDouble()
        val lighter = max(fgLum, bgLum)
        val darker = min(fgLum, bgLum)
        return (lighter + 0.05) / (darker + 0.05)
    }
}
