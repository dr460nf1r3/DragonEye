package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.junit.Assert.assertEquals
import org.junit.Test

private const val EXACT = 1e-3f

/**
 * Some cases are ported from packages/grafana-ui/src/components/RadialGauge/utils.test.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
class GaugeFrameTest {
    @Test
    fun `an arc and a circle fit in their space`() {
        val arc = frameOf(isCircle = false)
        val circle = frameOf(isCircle = true)

        assertEquals(100f / 1.8f, arc.radius, EXACT)
        assertEquals(50f, circle.radius, EXACT)
        assertEquals(Offset(x = 100f, y = 50f), circle.center)
        assertEquals(0f, circle.pointAt(share = 0f, distance = 50f).y, EXACT)
        assertEquals(arc.pointAt(share = 0f, distance = 9f).y, arc.pointAt(share = 1f, distance = 9f).y, EXACT)
    }

    @Test
    fun `labels take space from the arc`() {
        val frame = gaugeFrame(size = Size(width = 60f, height = 100f), isCircle = true, margin = 10f, side = 5f)

        assertEquals(25f, frame.radius, EXACT)
        assertEquals(Offset(x = 30f, y = 50f), frame.center)
    }

    @Test
    fun `the bar is a part of a third of the radius`() {
        val frame = frameOf(isCircle = true)

        assertEquals(50f / 3 / 2, frame.barWidth(factor = 0.5), EXACT)
        assertEquals(2f, frame.barWidth(factor = 0.01), EXACT)
        assertEquals(50f, frame.barWidth(factor = 9.0), EXACT)
    }

    @Test
    fun `segments have the gap that the dashboard chooses`() {
        val segments = frameOf(isCircle = true).segments(count = 4, spacing = 0.5, innerRadius = 40f)

        assertEquals(listOf(0f, 0.25f, 0.5f, 0.75f), segments.map { it.first })
        assertEquals(0.25f - 30f / 360, segments.first().second, EXACT)
    }

    @Test
    fun `a small gauge has fewer segments`() {
        val frame = frameOf(isCircle = true)

        assertEquals(8, frame.segments(count = 10, spacing = 2.0, innerRadius = 70f).size)
        assertEquals(5, frame.segments(count = 5, spacing = 1.0, innerRadius = 70f).size)
        assertEquals(56, frame.segments(count = 100, spacing = 0.3, innerRadius = 33.5f).size)
        assertEquals(1, frame.segments(count = 100, spacing = 0.3, innerRadius = 0f).size)
    }

    @Test
    fun `the bar goes from the neutral value to the value`() {
        assertEquals(0f to 0.4f, gaugeWith(neutral = 0f).filledPart(0.4f))
        assertEquals(0.5f to 0.8f, gaugeWith(neutral = 0.5f).filledPart(0.8f))
        assertEquals(0.2f to 0.5f, gaugeWith(neutral = 0.5f).filledPart(0.2f))
        assertEquals(0.5f to 1f, gaugeWith(neutral = 0.5f).filledPart(7f))
    }

    private fun gaugeWith(neutral: Float) =
        GaugeArc(
            color = ChartColor.Slot(0),
            ranges = emptyList(),
            hasRanges = false,
            hasLabels = false,
            neutral = neutral,
        )

    private fun frameOf(isCircle: Boolean) =
        gaugeFrame(size = Size(width = 200f, height = 100f), isCircle = isCircle, margin = 0f, side = 0f)
}
