package org.dr460nf1r3.dragoneye.core.chart.math

import org.junit.Assert.assertEquals
import org.junit.Test

class ViewportTest {
    private val hour = minutes(0L..60)

    @Test
    fun `the place under the fingers stays there`() {
        assertEquals(minutes(15L..45), zoomed(factor = 2.0, focus = 0.5))
        assertEquals(minutes(0L..30), zoomed(factor = 2.0, focus = 0.0))
        assertEquals(minutes(30L..60), zoomed(factor = 2.0, focus = 1.0))
        assertEquals(minutes(-30L..90), zoomed(factor = 0.5, focus = 0.5))
    }

    @Test
    fun `stops at the shortest and the longest time`() {
        assertEquals(TIME_REACH.lengths.first, zoomed(factor = 1e12, focus = 0.3).length())
        assertEquals(TIME_REACH.lengths.last, zoomed(factor = 1e-12, focus = 0.3).length())
    }

    @Test
    fun `ignores a factor that is not a number`() {
        listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY).forEach { factor ->
            assertEquals(hour, zoomed(factor = factor, focus = 0.5))
        }
    }

    @Test
    fun `a pan keeps the length`() {
        assertEquals(minutes(15L..75), pan(hour, fraction = 0.25, reach = TIME_REACH))
        assertEquals(minutes(-60L..0), pan(hour, fraction = -1.0, reach = TIME_REACH))
    }

    @Test
    fun `an axis with ends does not leave them`() {
        val reach = ViewReach(lengths = 10L..100, bounds = 0L..100)

        assertEquals(60L..100, pan(50L..90, fraction = 1.0, reach = reach))
        assertEquals(0L..40, pan(10L..50, fraction = -1.0, reach = reach))
        assertEquals(0L..80, zoom(window = 10L..50, factor = 0.5, focus = 0.5, reach = reach))
        assertEquals(0L..100, zoom(window = 10L..90, factor = 0.1, focus = 0.0, reach = reach))
    }

    private fun zoomed(
        factor: Double,
        focus: Double,
    ) = zoom(window = hour, factor = factor, focus = focus, reach = TIME_REACH)

    private fun minutes(period: LongRange) = period.first * MINUTE..period.last * MINUTE

    private fun LongRange.length() = last - first

    private companion object {
        const val MINUTE = 60_000L
    }
}
