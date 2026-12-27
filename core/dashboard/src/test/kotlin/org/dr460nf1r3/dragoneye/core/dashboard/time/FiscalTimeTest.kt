package org.dr460nf1r3.dragoneye.core.dashboard.time

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardCalendar
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.Month
import java.time.ZoneOffset

/**
 * The cases with a fiscal year.
 * Ported from packages/grafana-data/src/datetime/datemath.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class FiscalTimeTest {
    @Test
    fun `rounds to the start and the end of a fiscal year`() {
        assertEquals("2021-02-01" to "2022-01-31", period(Month.FEBRUARY, "2021-04-05", unit = "y"))
        assertEquals("2021-02-01" to "2022-01-31", period(Month.FEBRUARY, "2022-01-02", unit = "y"))
        assertEquals("2020-02-01" to "2021-01-31", period(Month.FEBRUARY, "2020-02-29", unit = "y"))
    }

    @Test
    fun `rounds to the start and the end of a fiscal quarter`() {
        assertEquals("2021-05-01" to "2021-07-31", period(Month.FEBRUARY, "2021-07-01", unit = "Q"))
        assertEquals("2021-11-01" to "2022-01-31", period(Month.FEBRUARY, "2022-01-01", unit = "Q"))
        assertEquals("2021-11-01" to "2022-01-31", period(Month.NOVEMBER, "2022-01-01", unit = "Q"))
        assertEquals("2023-05-01" to "2023-07-31", period(Month.AUGUST, "2023-07-05", unit = "Q"))
    }

    @Test
    fun `goes back before it rounds`() {
        assertEquals("2023-02-01", mathAt("2023-07-05", Month.AUGUST).start("now-1Q/fQ").day())
        assertEquals("2021-08-01", mathAt("2023-07-05", Month.AUGUST).start("now-1y/fy").day())
    }

    @Test
    fun `the plain units do not use the fiscal year`() {
        val math = mathAt("2023-07-05", Month.AUGUST)

        assertEquals("2023-01-01" to "2023-12-31", math.start("now/y").day() to math.end("now/y").day())
        assertEquals("2023-07-01" to "2023-09-30", math.start("now/Q").day() to math.end("now/Q").day())
    }

    @Test
    fun `the week starts on the day of the dashboard`() {
        val calendar = DashboardCalendar(weekStart = DayOfWeek.SATURDAY)

        val period = QueryPeriod(Instant.parse("2026-12-24T12:00:00Z"), ZoneOffset.UTC, calendar)

        assertEquals("2026-12-19", period.rangeOf(TimeWindow(from = "now/w", to = "now"))?.start.day())
    }

    @Test
    fun `a period uses the fiscal year of the dashboard`() {
        val calendar = DashboardCalendar(fiscalYearStart = Month.APRIL)

        val period = QueryPeriod(Instant.parse("2026-12-24T12:00:00Z"), ZoneOffset.UTC, calendar)

        assertEquals("2026-04-01", period.rangeOf(TimeWindow(from = "now/fy", to = "now"))?.start.day())
    }

    private fun period(
        yearStart: Month,
        day: String,
        unit: String,
    ) = mathAt(day, yearStart).run { start("now/f$unit").day() to end("now/f$unit").day() }

    private fun mathAt(
        day: String,
        yearStart: Month,
    ) = TimeMath(
        now = Instant.parse("${day}T06:06:06Z"),
        zone = ZoneOffset.UTC,
        weekStart = DayOfWeek.SUNDAY,
        fiscalYearStart = yearStart,
    )

    private fun Instant?.day() = this?.atOffset(ZoneOffset.UTC)?.toLocalDate()?.toString()
}
