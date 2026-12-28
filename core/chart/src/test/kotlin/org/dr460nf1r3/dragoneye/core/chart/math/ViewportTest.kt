package org.dr460nf1r3.dragoneye.core.chart.math

import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant

class ViewportTest {
    private val start = Instant.parse("2026-03-10T10:00:00Z")
    private val hour = TimeRange(start = start, end = start + Duration.ofHours(1))

    @Test
    fun `the time under the fingers stays there`() {
        assertEquals(minutes(15L..45), zoom(hour, factor = 2.0, focus = 0.5))
        assertEquals(minutes(0L..30), zoom(hour, factor = 2.0, focus = 0.0))
        assertEquals(minutes(30L..60), zoom(hour, factor = 2.0, focus = 1.0))
        assertEquals(minutes(-30L..90), zoom(hour, factor = 0.5, focus = 0.5))
    }

    @Test
    fun `stops at the shortest and the longest window`() {
        assertEquals(MIN_VIEWPORT, zoom(hour, factor = 1e12, focus = 0.3).length())
        assertEquals(MAX_VIEWPORT, zoom(hour, factor = 1e-12, focus = 0.3).length())
    }

    @Test
    fun `ignores a factor that is not a number`() {
        listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY).forEach { factor ->
            assertEquals(hour, zoom(hour, factor = factor, focus = 0.5))
        }
    }

    @Test
    fun `a pan keeps the length`() {
        assertEquals(minutes(15L..75), pan(hour, fraction = 0.25))
        assertEquals(minutes(-60L..0), pan(hour, fraction = -1.0))
    }

    private fun minutes(period: LongRange) =
        TimeRange(start = start + Duration.ofMinutes(period.first), end = start + Duration.ofMinutes(period.last))

    private fun TimeRange.length() = Duration.between(start, end)
}
