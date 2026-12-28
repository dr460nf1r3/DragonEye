package org.dr460nf1r3.dragoneye.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import org.dr460nf1r3.dragoneye.core.look.ThemeContrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BrandColorsTest {
    @Test
    fun `each text and icon has enough contrast on its container`() {
        forEachScheme { name, scheme ->
            scheme.pairs().forEach { (role, colors) -> assertContrast("$name $role", colors, TEXT) }
        }
    }

    @Test
    fun `text and coloured text have enough contrast on each surface`() {
        forEachScheme { name, scheme ->
            scheme.surfaces().forEachIndexed { index, surface ->
                scheme.textColors().forEach { (role, color) ->
                    assertContrast("$name $role on surface $index", color to surface, TEXT)
                }
                assertContrast("$name outline on surface $index", scheme.outline to surface, GRAPHIC)
            }
        }
    }

    @Test
    fun `more contrast makes quiet text stronger`() {
        listOf(false, true).forEach { isDark ->
            val ratios =
                ThemeContrast.entries.map { contrast ->
                    brandScheme(isDark, contrast).run { contrastRatio(first = onSurfaceVariant, second = surface) }
                }
            assertTrue("$ratios", ratios.zipWithNext().all { (less, more) -> more > less + 1 })
        }
    }

    @Test
    fun `a scheme tells the contrast that it was made for`() {
        ThemeContrast.entries.forEach { contrast ->
            assertEquals(contrast, brandScheme(isDark = false, contrast).contrast)
            assertEquals(contrast, brandScheme(isDark = true, contrast).contrast)
        }
    }

    private fun forEachScheme(check: (String, ColorScheme) -> Unit) = BRAND_SCHEMES.forEach(check)

    private fun ColorScheme.surfaces(): List<Color> =
        listOf(
            surface,
            surfaceContainerLowest,
            surfaceContainerLow,
            surfaceContainer,
            surfaceContainerHigh,
            surfaceContainerHighest,
        )

    private fun ColorScheme.textColors(): Map<String, Color> =
        mapOf(
            "onSurface" to onSurface,
            "onSurfaceVariant" to onSurfaceVariant,
            "primary" to primary,
            "secondary" to secondary,
            "tertiary" to tertiary,
            "error" to error,
        )

    private fun ColorScheme.pairs(): Map<String, Pair<Color, Color>> =
        mapOf(
            "onPrimary" to (onPrimary to primary),
            "onPrimaryContainer" to (onPrimaryContainer to primaryContainer),
            "onSecondary" to (onSecondary to secondary),
            "onSecondaryContainer" to (onSecondaryContainer to secondaryContainer),
            "onTertiary" to (onTertiary to tertiary),
            "onTertiaryContainer" to (onTertiaryContainer to tertiaryContainer),
            "onError" to (onError to error),
            "onErrorContainer" to (onErrorContainer to errorContainer),
            "onBackground" to (onBackground to background),
            "inverseOnSurface" to (inverseOnSurface to inverseSurface),
            "inversePrimary" to (inversePrimary to inverseSurface),
            "onPrimaryFixed" to (onPrimaryFixed to primaryFixed),
            "onPrimaryFixedVariant" to (onPrimaryFixedVariant to primaryFixedDim),
            "onSecondaryFixed" to (onSecondaryFixed to secondaryFixed),
            "onSecondaryFixedVariant" to (onSecondaryFixedVariant to secondaryFixedDim),
            "onTertiaryFixed" to (onTertiaryFixed to tertiaryFixed),
            "onTertiaryFixedVariant" to (onTertiaryFixedVariant to tertiaryFixedDim),
        )
}
