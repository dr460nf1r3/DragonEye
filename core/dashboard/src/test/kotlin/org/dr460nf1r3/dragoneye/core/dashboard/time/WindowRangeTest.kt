package org.dr460nf1r3.dragoneye.core.dashboard.time

import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class WindowRangeTest {
    private val now = Instant.parse("2026-12-27T12:00:00Z")
    private val berlin = ZoneId.of("Europe/Berlin")

    @Test
    fun `a window is a range at a time and in a zone`() {
        assertEquals(TimeRange(start = now.minusSeconds(3600), end = now), range(from = "now-1h", to = "now"))
        assertEquals(
            TimeRange(start = Instant.parse("2026-12-26T23:00:00Z"), end = now),
            range(from = "now/d", to = "now"),
        )
    }

    @Test
    fun `a window that the app cannot read has no range`() {
        assertNull(range(from = "yesterday", to = "now"))
        assertNull(range(from = "now", to = "now-1h"))
    }

    private fun range(
        from: String,
        to: String,
    ) = TimeWindow(from, to).rangeAt(now, berlin)
}
