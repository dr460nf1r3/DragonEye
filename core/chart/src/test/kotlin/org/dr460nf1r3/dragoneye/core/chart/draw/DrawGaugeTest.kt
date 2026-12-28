package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.GaugeBar
import org.dr460nf1r3.dragoneye.core.dashboard.model.GaugeBar.Endpoint
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private const val EXACT = 0.01f

/**
 * The mark at the end of the bar. The gauge is a circle with a radius of 100 and a bar with a width of 20, so its line
 * has a distance of 90 from the center. The cases are ported from
 * packages/grafana-ui/src/components/RadialGauge/RadialArcPathEndpointMarks.test.tsx of Grafana 13.4.0 (Apache-2.0).
 * The app only marks the value, and not the other end of the bar.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DrawGaugeTest {
    @Test
    fun `a point is on the line of the bar at the value`() {
        assertMark(center = Offset(x = 190f, y = 100f), radius = 4f, draw(Endpoint.POINT, share = 0.25f))
    }

    @Test
    fun `a glow is wider than the bar`() {
        assertMark(center = Offset(x = 190f, y = 100f), radius = 20f, draw(Endpoint.GLOW, share = 0.25f))
    }

    @Test
    fun `the mark is at the start of the bar if the value is below the neutral one`() {
        assertMark(
            center = Offset(x = 190f, y = 100f),
            radius = 4f,
            draw(Endpoint.POINT, share = 0.25f, neutral = 0.5f),
        )
    }

    @Test
    fun `a gauge without a bar or without the option has no mark`() {
        assertEquals(emptyList<Any>(), draw(Endpoint.NONE, share = 0.25f))
        assertEquals(emptyList<Any>(), draw(Endpoint.POINT, share = 0f))
    }

    private fun assertMark(
        center: Offset,
        radius: Float,
        actual: List<DrawnShapes.Circle>,
    ) {
        val mark = actual.single()
        assertEquals(0f, (mark.center - center).getDistance(), EXACT)
        assertEquals(radius, mark.radius, EXACT)
    }

    private fun draw(
        endpoint: Endpoint,
        share: Float,
        neutral: Float = 0f,
    ): List<DrawnShapes.Circle> {
        val gauge =
            GaugeArc(
                color = ChartColor.Slot(0),
                ranges = emptyList(),
                hasRanges = false,
                hasLabels = false,
                isCircle = true,
                bar = GaugeBar(widthFactor = 0.6, endpoint = endpoint, hasGradient = false),
                neutral = neutral,
            )
        val colors = ChartColors(lightColorScheme())
        val shapes =
            DrawnShapes.drawn(Size(width = 200f, height = 200f)) {
                drawGauge(GaugeScene(gauge = gauge, size = size, text = plotText(), colors = colors), share, colors)
            }
        return shapes.circles
    }
}
