package org.dr460nf1r3.dragoneye.core.chart.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeriesPaletteTest {
    private val wallpapers = (0..<360 step 15).map { Color.hsv(it.toFloat(), saturation = 0.6f, value = 0.6f) }
    private val schemes = listOf(lightColorScheme(), darkColorScheme())

    @Test
    fun `each series has enough contrast with each wallpaper`() {
        schemes.forEach { scheme ->
            wallpapers.forEach { primary ->
                val palette = SeriesPalette(primary = primary, surface = scheme.surface)
                val colors =
                    List(SERIES_COLORS, palette::series) + (0..<360 step 30).map { palette.fixed(it.toDouble()) }

                val lowest = colors.minOf { contrastRatio(first = it, second = scheme.surfaceContainerHigh) }

                assertTrue("$lowest with $primary", lowest >= 3f)
            }
        }
    }

    @Test
    fun `the first series has the hue of the theme and the next ones differ`() {
        val palette = SeriesPalette(primary = Color.Blue, surface = Color.White)
        val first = palette.series(0)

        assertTrue(first.toString(), first.blue > first.red && first.blue > first.green)
        assertEquals(SERIES_COLORS, List(SERIES_COLORS, palette::series).distinct().size)
        assertNotEquals(palette.series(0), palette.series(1))
    }

    @Test
    fun `text on a mark is readable`() {
        schemes.forEach { scheme ->
            val marks =
                wallpapers.flatMap { primary ->
                    List(SERIES_COLORS, SeriesPalette(primary = primary, surface = scheme.surface)::series)
                }
            val colors = ChartColors(scheme)
            val lowest =
                (marks + Severity.entries.map(colors::colorOf)).minOf {
                    contrastRatio(first = colors.textOn(it), second = it)
                }

            assertTrue("$lowest", lowest >= 4.5f)
        }
    }
}
