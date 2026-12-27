package org.dr460nf1r3.dragoneye.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.colorOf
import org.dr460nf1r3.dragoneye.core.ui.status.iconColorOn
import org.junit.Assert.assertTrue
import org.junit.Test

class BrandColorsTest {
    @Test
    fun `text has enough contrast on each surface`() {
        forEachScheme { name, scheme ->
            val surfaces =
                listOf(
                    scheme.surface,
                    scheme.surfaceContainerLowest,
                    scheme.surfaceContainer,
                    scheme.surfaceContainerHighest,
                )
            surfaces.forEach { surface ->
                assertContrast(what = "$name onSurface", first = scheme.onSurface, second = surface, minimum = TEXT)
                assertContrast(
                    what = "$name onSurfaceVariant",
                    first = scheme.onSurfaceVariant,
                    second = surface,
                    minimum = TEXT,
                )
            }
            assertContrast(
                what = "$name error text",
                first = scheme.onErrorContainer,
                second = scheme.errorContainer,
                minimum = TEXT,
            )
            assertContrast(
                what = "$name warning text",
                first = scheme.onTertiaryContainer,
                second = scheme.tertiaryContainer,
                minimum = TEXT,
            )
        }
    }

    @Test
    fun `each severity is visible on the surface and its icon on the mark`() {
        forEachScheme { name, scheme ->
            Severity.entries.forEach { severity ->
                val mark = scheme.colorOf(severity)
                assertContrast(what = "$name $severity mark", first = mark, second = scheme.surface, minimum = GRAPHIC)
                assertContrast(
                    what = "$name $severity icon",
                    first = scheme.iconColorOn(severity),
                    second = mark,
                    minimum = GRAPHIC,
                )
            }
        }
    }

    private fun forEachScheme(check: (String, ColorScheme) -> Unit) {
        check("light", BrandLight)
        check("dark", BrandDark)
    }

    private fun assertContrast(
        what: String,
        first: Color,
        second: Color,
        minimum: Double,
    ) {
        val (dark, light) = listOf(first.luminance(), second.luminance()).sorted()
        val contrast = (light + FLARE) / (dark + FLARE)
        assertTrue("$what has a contrast of $contrast", contrast >= minimum)
    }

    private companion object {
        const val TEXT = 4.5
        const val GRAPHIC = 3.0
        const val FLARE = 0.05
    }
}
