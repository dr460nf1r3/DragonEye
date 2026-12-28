package org.dr460nf1r3.dragoneye.core.chart.time

import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.ui.time.TimeText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
class WindowTextTest {
    private val berlin = ZoneId.of("Europe/Berlin")
    private val start = ZonedDateTime.of(2026, 3, 10, 13, 0, 0, 0, berlin)

    @Test
    fun `names a period like a person`() {
        assertEquals("Last 6 hours", text(from = "now-6h", to = "now"))
        assertEquals("Last 1 hour", text(from = "now-1h", to = "now"))
        assertEquals("Last 6 months", text(from = "now-6M", to = "now"))
        assertEquals("Last 45 minutes", text(from = "now-45m", to = "now"))
        assertEquals("Yesterday", text(from = "now-1d/d", to = "now-1d/d"))
        assertEquals("Previous fiscal quarter", text(from = "now-1Q/fQ", to = "now-1Q/fQ"))
        assertEquals("This fiscal year so far", text(from = "now/fy", to = "now"))
        assertEquals("This week so far", text(from = "now/w", to = "now"))
    }

    @Test
    fun `a period without a name shows both borders`() {
        assertEquals("now-1h to now-5m", text(from = "now-1h", to = "now-5m"))
        assertEquals("now-\u0663h to now", text(from = "now-\u0663h", to = "now"))
        assertEquals("now-99999999999h to now", text(from = "now-99999999999h", to = "now"))
    }

    @Test
    fun `an absolute period is in the zone of the dashboard and has one date for one day`() {
        assertEquals("Mar 10, 2026, 1:00\u202fPM to 3:30\u202fPM", period(from = start, to = start.plusMinutes(150)))
        assertEquals(
            "Mar 10, 2026, 1:00\u202fPM to Mar 11, 2026, 1:00\u202fPM",
            period(from = start, to = start.plusDays(1)),
        )
    }

    @Test
    fun `a custom period must end after its start`() {
        assertNull(CustomPeriod(start, start).toWindow())
        assertNull(CustomPeriod(start, start.minusMinutes(1)).toWindow())
        assertEquals(
            TimeWindow(from = "1773144000000", to = "1773144060000"),
            CustomPeriod(start, start.plusMinutes(1)).toWindow(),
        )
    }

    private fun period(
        from: ZonedDateTime,
        to: ZonedDateTime,
    ) = CustomPeriod(start = from, end = to).toWindow()!!.let { text(from = it.from, to = it.to) }

    private fun text(
        from: String,
        to: String,
    ): String {
        val resources = RuntimeEnvironment.getApplication().resources
        return TimeWindow(from, to).text(resources, berlin, TimeText(resources, berlin, is24Hour = false))
    }
}
