package org.dr460nf1r3.dragoneye.feature.history.filter

import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class HistoryPeriodTest {
    private val berlin = ZoneId.of("Europe/Berlin")

    @Test
    fun `chosen days are complete in the time zone of the phone, also when the clocks change`() {
        val day = LocalDate.of(2026, 3, 29)

        assertEquals(
            TimeRange(start = Instant.parse("2026-03-28T23:00:00Z"), end = Instant.parse("2026-03-29T21:59:59.999Z")),
            daysFrom(first = day, last = day, zone = berlin),
        )
    }

    @Test
    fun `the picker opens with the chosen days`() {
        val range = daysFrom(first = LocalDate.of(2026, 12, 24), last = LocalDate.of(2026, 12, 26), zone = berlin)

        assertEquals(
            listOf("2026-12-24T00:00:00Z", "2026-12-26T00:00:00Z").map { Instant.parse(it).toEpochMilli() },
            listOf(range.start, range.end).map { it.toPickerMillis(berlin) },
        )
    }
}
