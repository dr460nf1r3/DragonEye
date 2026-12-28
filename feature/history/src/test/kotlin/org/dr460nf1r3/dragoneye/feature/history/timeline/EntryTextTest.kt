package org.dr460nf1r3.dragoneye.feature.history.timeline

import org.dr460nf1r3.dragoneye.core.ui.time.TimeText
import org.dr460nf1r3.dragoneye.feature.history.NOW
import org.dr460nf1r3.dragoneye.feature.history.minutesAgo
import org.dr460nf1r3.dragoneye.feature.history.occurrence
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class EntryTextTest {
    private val resources = RuntimeEnvironment.getApplication().resources
    private val times = TimeText(resources, ZoneOffset.UTC, is24Hour = true)
    private val text = EntryText(resources = resources, times = times, zone = ZoneOffset.UTC, now = NOW)

    @Test
    fun `an end on another day has its date`() {
        assertEquals("13:30 – 14:00", text.times(resolved(start = 60, end = 30)))
        assertEquals("23:30 – Dec 27, 2026, 14:00", text.times(resolved(start = 900, end = 30)))
    }

    @Test
    fun `an alert without an end has only its start`() {
        listOf(Ending.Firing, Ending.Missed, Ending.Unchecked).forEach { ending ->
            assertEquals("13:30", text.times(open(ending)))
        }
    }

    @Test
    fun `a duration has at most two units`() {
        val minutesOfDay = 24L * 60
        assertEquals("Resolved after 10 min", text.state(resolved(start = 20, end = 10)))
        assertEquals("Resolved after 2 hr, 5 min", text.state(resolved(start = 135, end = 10)))
        assertEquals("Resolved after 1 day, 1 hr", text.state(resolved(start = minutesOfDay + 95, end = 0)))
        assertEquals("Resolved after 3 days", text.state(resolved(start = 3 * minutesOfDay + 5, end = 0)))
        assertEquals("Resolved after < 1 min", text.state(resolved(start = 1, end = 1)))
    }

    @Test
    fun `only an alert that Alertmanager confirms fires`() {
        assertEquals("Fires for 1 hr", text.state(open(Ending.Firing)))
        assertEquals("End not known", text.state(open(Ending.Missed)))
        assertEquals("No end received", text.state(open(Ending.Unchecked)))
    }

    @Test
    fun `names the last two days`() {
        val today = LocalDate.of(2026, 12, 27)

        assertEquals(
            listOf("Today", "Yesterday", "Friday, December 25, 2026"),
            (0L..2L).map { text.day(today.minusDays(it)) },
        )
    }

    private fun resolved(
        start: Long,
        end: Long,
    ) = HistoryEntry(occurrence(id = 1, start = start, end = end), Ending.Resolved(minutesAgo(end)))

    private fun open(ending: Ending) = HistoryEntry(occurrence(id = 1, start = 60, end = null), ending)
}
