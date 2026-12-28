package org.dr460nf1r3.dragoneye.core.chart.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.luminance
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.format.RampStyle
import org.dr460nf1r3.dragoneye.core.chart.format.rampStyleOf
import org.dr460nf1r3.dragoneye.core.ui.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorRampTest {
    private val schemes = listOf(lightColorScheme(), darkColorScheme())
    private val shares = (0..20).map { it / 20.0 }
    private val names =
        listOf("continuous-GrYlRd", "continuous-BlYlRd", "continuous-YlBl", "continuous-Reds", "continuous-viridis") +
            listOf("RdGy", "Greys", "YlOrBr", "Turbo", "Purples")

    @Test
    fun `a higher value has more contrast, and in a ramp with a middle a value further from it`() {
        eachRamp { scheme, style ->
            val contrasts = shares.map { contrast(scheme, style, it) }
            val (low, high) = contrasts.take(11).reversed() to contrasts.drop(10)

            if (style is RampStyle.Diverging) assertRising(style, low) else assertRising(style, contrasts)
            assertRising(style, high)
        }
    }

    @Test
    fun `each end is visible on the background`() {
        eachRamp { scheme, style ->
            val ends = if (style is RampStyle.Diverging) listOf(0.0, 1.0) else listOf(1.0)

            assertTrue("$style", ends.all { contrast(scheme, style, it) >= 3f })
        }
    }

    @Test
    fun `the ends of a ramp with a middle differ also without their hue`() {
        eachRamp { scheme, style ->
            if (style is RampStyle.Diverging) {
                assertTrue("$style", contrast(scheme, style, 1.0) > contrast(scheme, style, 0.0) + 0.5f)
            }
        }
    }

    @Test
    fun `a mark is visible and a text is readable for each value`() {
        eachRamp { scheme, style ->
            val colors = ChartColors(scheme)
            val background = scheme.surfaceContainerHigh
            shares.map { ChartColor.Ramp(style, it) }.forEach { color ->
                val (filled, text) = colors.containerOf(color)

                assertTrue("$color", contrastRatio(first = colors.colorOf(color), second = background) >= 3f)
                assertTrue("$color", contrastRatio(first = colors.textColorOf(color), second = background) >= 4.5f)
                assertTrue("$color", contrastRatio(first = text, second = filled) >= 4.5f)
            }
        }
    }

    @Test
    fun `a value outside the range has the colour of the end`() {
        val ramp = ColorRamp(RampStyle.OneHue(0.0), isDark = false)

        assertEquals(ramp.colorAt(0.0), ramp.colorAt(-3.0))
        assertEquals(ramp.colorAt(1.0), ramp.colorAt(7.0))
        assertEquals(ramp.colorAt(0.0), ramp.colorAt(Double.NaN))
    }

    @Test
    fun `the hues of the scheme are at the ends`() {
        val ramp = ColorRamp(checkNotNull(rampStyleOf("continuous-GrYlRd")), isDark = false)
        val (low, middle, high) = listOf(0.0, 0.5, 1.0).map(ramp::colorAt)

        assertTrue("$low", low.green > low.red && low.green > low.blue)
        assertTrue("$high", high.red > high.green && high.red > high.blue)
        assertEquals("$middle", middle.red, middle.blue, 0.01f)
    }

    private fun eachRamp(check: (ColorScheme, RampStyle) -> Unit) {
        schemes.forEach { scheme -> names.forEach { check(scheme, checkNotNull(rampStyleOf(it))) } }
    }

    private fun contrast(
        scheme: ColorScheme,
        style: RampStyle,
        share: Double,
    ): Float {
        val ramp = ColorRamp(style, isDark = scheme.surface.luminance() < 0.5f)
        return contrastRatio(first = ramp.colorAt(share), second = scheme.surfaceContainerHigh)
    }

    private fun assertRising(
        style: RampStyle,
        contrasts: List<Float>,
    ) {
        val visible = contrasts.dropWhile { it < 1.3f }
        assertTrue("$style $contrasts", visible.zipWithNext().all { (first, second) -> first < second })
    }
}
