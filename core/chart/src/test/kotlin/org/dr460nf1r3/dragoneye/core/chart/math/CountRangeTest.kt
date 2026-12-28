package org.dr460nf1r3.dragoneye.core.chart.math

import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Shown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Ported from public/app/plugins/panel/heatmap/utils.test.ts of Grafana 13.4.0 (AGPL-3.0-only). */
class CountRangeTest {
    private val all = Shown(above = null)
    private val counts = listOf(10.0, 20.0, 5.0, 30.0)

    @Test
    fun `calculates the limits from the values`() {
        assertEquals(5.0..30.0, countRange(counts, all))
        assertEquals(42.0..42.0, countRange(listOf(42.0), all))
        assertEquals(-30.0..-5.0, countRange(listOf(-10.0, -20.0, -5.0, -30.0), all))
        assertEquals(-10.0..30.0, countRange(listOf(-10.0, 20.0, -5.0, 30.0), all))
        assertNull(countRange(emptyList(), all))
    }

    @Test
    fun `uses the limits of the dashboard, also inside of the values`() {
        assertEquals(0.0..30.0, countRange(counts, all, min = 0.0))
        assertEquals(15.0..30.0, countRange(counts, all, min = 15.0))
        assertEquals(5.0..50.0, countRange(counts, all, max = 50.0))
        assertEquals(5.0..25.0, countRange(counts, all, max = 25.0))
        assertEquals(0.0..50.0, countRange(counts = counts, shown = all, min = 0.0, max = 50.0))
    }

    @Test
    fun `excludes the hidden values`() {
        val steps = listOf(5.0, 10.0, 15.0, 20.0, 25.0, 30.0)

        assertEquals(15.0..30.0, countRange(steps, Shown(above = 10.0)))
        assertEquals(5.0..15.0, countRange(steps, Shown(above = 4.0, below = 16.0)))
        assertEquals(15.0..20.0, countRange(steps, Shown(above = 10.0, below = 25.0)))
        assertEquals(
            0.0..50.0,
            countRange(counts = steps, shown = Shown(above = 10.0, below = 25.0), min = 0.0, max = 50.0),
        )
        assertNull(countRange(steps, Shown(above = 40.0)))
        assertNull(countRange(steps, Shown(above = null, below = 5.0)))
    }

    @Test
    fun `maps the values to the steps of the palette`() {
        assertEquals(listOf(0, 1, 2, 3, 4), stepsOf(0.0..100.0, 0.0, 25.0, 50.0, 75.0, 100.0))
        assertEquals(listOf(0, 2, 4), stepsOf(10.0..20.0, 10.0, 15.0, 20.0))
        assertEquals(listOf(0, 1, 2, 3, 4), stepsOf(-100.0..0.0, -100.0, -75.0, -50.0, -25.0, 0.0))
        assertEquals(128, (0.0..100.0).stepOf(count = 50.0, steps = 256))
        assertEquals(0, (0.0..100.0).stepOf(count = 100.0, steps = 1))
    }

    @Test
    fun `a value outside the limits has the first or the last step`() {
        assertEquals(listOf(0, 0, 4, 4), stepsOf(10.0..20.0, 5.0, 8.0, 25.0, 30.0))
        assertEquals(listOf(0), stepsOf(-100.0..-50.0, -200.0))
    }

    @Test
    fun `handles a range without a length`() {
        assertEquals(listOf(0, 0), stepsOf(10.0..10.0, 10.0, 10.0))
        assertEquals(listOf(0), stepsOf(-50.0..-50.0, -50.0))
    }

    private fun stepsOf(
        range: ClosedFloatingPointRange<Double>,
        vararg counts: Double,
    ) = counts.map { range.stepOf(count = it, steps = 5) }
}
