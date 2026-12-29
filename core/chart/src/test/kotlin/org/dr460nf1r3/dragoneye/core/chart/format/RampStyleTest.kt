package org.dr460nf1r3.dragoneye.core.chart.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RampStyleTest {
    @Test
    fun `the name of a scheme chooses its form`() {
        val styles = listOf("continuous-blues", "continuous-BlPu", "continuous-RdYlGr", "RdBu").map(::rampStyleOf)

        assertEquals(
            listOf(
                RampStyle.OneHue(215.0),
                RampStyle.TwoHues(low = 215.0, high = 280.0),
                RampStyle.Diverging(low = 0.0, high = 120.0),
                RampStyle.Diverging(low = 215.0, high = 0.0),
            ),
            styles,
        )
    }

    /** The continuous colour modes and the schemes of the heatmap in Grafana 13.4.0. */
    @Test
    fun `each scheme of Grafana has a ramp`() {
        val modes = "viridis magma plasma inferno cividis GrYlRd RdYlGr BlYlRd YlRd BlPu YlBl blues reds greens purples"
        val schemes =
            "BrBG PiYG PRGn PuOr RdBu RdGy RdYlBu RdYlGn Spectral Blues Greens Greys Oranges Purples Reds Turbo " +
                "Cividis Viridis Magma Inferno Plasma Warm Cool Cubehelix BuGn BuPu GnBu OrRd PuBuGn PuBu PuRd RdPu " +
                "YlGnBu YlGn YlOrBr YlOrRd Rainbow Sinebow"
        val names = modes.split(" ").map { "continuous-$it" } + schemes.split(" ")

        assertEquals(emptyList<String>(), names.filter { rampStyleOf(it) == null })
    }

    @Test
    fun `another colour mode has no ramp`() {
        assertNull(rampStyleOf("palette-classic"))
    }
}
