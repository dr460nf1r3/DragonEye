package org.dr460nf1r3.dragoneye.core.chart.theme

import androidx.compose.material3.lightColorScheme
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Colors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
    fun `an opacity grows with the exponent or evenly`() {
        val fill = Colors(fill = "dark-orange", steps = 5, exponent = 0.5)

        assertEquals(listOf(0f, 0.5f, 0.71f, 0.87f, 1f), opacitiesOf(fill))
        assertEquals(listOf(0f, 0.25f, 0.5f, 0.75f, 1f), opacitiesOf(fill.copy(exponent = null)))
        assertEquals(opacitiesOf(fill), opacitiesOf(fill.copy(isReversed = true)))
        assertEquals(1, colors.heatmapPalette(fill).distinctBy { it.copy(alpha = 1f) }.size)
    }

    private fun opacitiesOf(colors: Colors) =
        this.colors.heatmapPalette(colors).map { Math.round(it.alpha * 100) / 100f }
}
