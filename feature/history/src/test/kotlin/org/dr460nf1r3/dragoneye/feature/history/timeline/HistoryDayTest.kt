package org.dr460nf1r3.dragoneye.feature.history.timeline

import org.dr460nf1r3.dragoneye.feature.history.minutesAgo
import org.dr460nf1r3.dragoneye.feature.history.occurrence
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class HistoryDayTest {
    // 00:30 on the 27th, and 23:40 and 23:20 on the 26th in UTC.
    private val entries =
        listOf(840L, 890L, 910L).mapIndexed { index, start ->
            HistoryEntry(occurrence(id = index.toLong(), start = start), Ending.Resolved(minutesAgo(0)))
        }

    @Test
    fun `an alert belongs to the day of its start in the time zone`() {
        assertEquals(
            listOf(LocalDate.of(2026, 12, 27) to listOf(0L), LocalDate.of(2026, 12, 26) to listOf(1L, 2L)),
            days(ZoneOffset.UTC),
        )
        assertEquals(listOf(LocalDate.of(2026, 12, 27) to listOf(0L, 1L, 2L)), days(ZoneId.of("Europe/Berlin")))
    }

    private fun days(zone: ZoneId) = entries.byDay(zone).map { day -> day.date to day.entries.map { it.occurrence.id } }
}
