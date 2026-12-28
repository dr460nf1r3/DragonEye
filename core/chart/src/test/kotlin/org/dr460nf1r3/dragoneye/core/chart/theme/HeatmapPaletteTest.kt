package org.dr460nf1r3.dragoneye.core.chart.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import org.dr460nf1r3.dragoneye.core.chart.format.RAMP_STYLES
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Colors
import org.dr460nf1r3.dragoneye.core.ui.theme.contrastRatio
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HeatmapPaletteTest {
    private val colors = ChartColors(lightColorScheme())

    @Test
    fun `a scheme has as many colours as the dashboard wants, and can go the other way`() {
        val palette = colors.heatmapPalette(Colors(scheme = "Blues", steps = 5))

        assertEquals(5, palette.distinct().size)
        assertEquals(palette.reversed(), colors.heatmapPalette(Colors("Blues", steps = 5, isReversed = true)))
        assertNotEquals(palette, colors.heatmapPalette(Colors("Greens", steps = 5)))
    }

    @Test
    fun `an unknown scheme is Spectral, as in Grafana`() {
        assertEquals(colors.heatmapPalette(Colors("Spectral")), colors.heatmapPalette(Colors("Mine")))
    }

    @Test
    fun `an opacity grows with the exponent or evenly, from the first one that is visible`() {
        val fill = Colors(fill = "dark-orange", steps = 5, exponent = 0.5)

        assertArrayEquals(floatArrayOf(0f, 0.5f, 0.71f, 0.87f, 1f), shareOfWay(fill), 0.01f)
        assertArrayEquals(floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f), shareOfWay(fill.copy(exponent = null)), 0.01f)
        assertEquals(colors.heatmapPalette(fill), colors.heatmapPalette(fill.copy(isReversed = true)))
        assertEquals(1, colors.heatmapPalette(fill).distinctBy { it.copy(alpha = 1f) }.size)
    }

    /** The lines of the grid have a contrast of 1.55 on a light card, so 1.5 is as visible as they are. */
    @Test
    fun `the cell of the lowest count is not taken for an empty one`() {
        val schemes = RAMP_STYLES.keys.flatMap { listOf(Colors(it, steps = 64), Colors(it, steps = 2)) }
        val fills = listOf("dark-orange", "green", "yellow", "#ffffff").map { Colors(fill = it, exponent = 0.5) }

        listOf(lightColorScheme(), darkColorScheme()).forEach { scheme ->
            (schemes + fills).forEach { options ->
                val faintest = ChartColors(scheme).heatmapPalette(options).minOf { contrastOf(it, scheme) }
                assertTrue("$options $faintest", faintest >= 1.5f)
            }
        }
    }

    private fun contrastOf(
        cell: Color,
        scheme: ColorScheme,
    ) = listOf(scheme.surface, scheme.surfaceContainerLow).minOf { background ->
        contrastRatio(first = cell.compositeOver(background), second = background)
    }

    private fun shareOfWay(options: Colors): FloatArray {
        val opacities = colors.heatmapPalette(options).map { it.alpha }
        val first = opacities.first()
        return opacities.map { (it - first) / (1 - first) }.toFloatArray()
    }
}
