package org.dr460nf1r3.dragoneye.core.chart.time

import org.dr460nf1r3.dragoneye.core.dashboard.time.rangeAt
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

private val NOW_TIME = Instant.parse("2026-03-10T10:05:00Z")

/** A window with a mistake in its text would be a choice that shows no data. */
class WindowChoicesTest {
    @Test
    fun `each period of the calendar has a time`() {
        val broken = CalendarWindow.entries.filter { it.window.rangeAt(NOW_TIME, ZoneOffset.UTC) == null }

        assertEquals(emptyList<CalendarWindow>(), broken)
    }

    @Test
    fun `the last windows go from the shortest to the longest one`() {
        val lengths =
            LAST_WINDOWS.map { window ->
                window.rangeAt(NOW_TIME, ZoneOffset.UTC)?.run { Duration.between(start, end) } ?: Duration.ZERO
            }

        assertEquals(lengths.sorted(), lengths)
        assertEquals(Duration.ofMinutes(5), lengths.first())
    }
}
