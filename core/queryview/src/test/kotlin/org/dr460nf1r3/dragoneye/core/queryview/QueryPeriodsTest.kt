package org.dr460nf1r3.dragoneye.core.queryview

import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceZone
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

private val NOW = Instant.parse("2026-12-27T14:30:00Z")

class QueryPeriodsTest {
    private val periods = QueryPeriods(Clock.fixed(NOW, ZoneOffset.UTC), FakeDeviceZone(ZoneId.of("Europe/Berlin")))

    @Test
    fun `a window is read at this time and in the zone of the phone`() {
        assertEquals(
            TimeRange(start = NOW - Duration.ofHours(6), end = NOW),
            periods.rangeOf(TimeWindow(from = "now-6h", to = "now")),
        )
        assertEquals(
            Instant.parse("2026-12-26T23:00:00Z"),
            periods.rangeOf(TimeWindow(from = "now/d", to = "now")).start,
        )
    }

    @Test
    fun `a window that is not valid is the last hour`() {
        assertEquals(
            TimeRange(start = NOW - Duration.ofHours(1), end = NOW),
            periods.rangeOf(TimeWindow(from = "never", to = "now")),
        )
    }
}
