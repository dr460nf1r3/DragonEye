package org.dr460nf1r3.dragoneye.core.chart.event

import org.dr460nf1r3.dragoneye.core.chart.math.toWindow
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_START
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class EventMarksTest {
    @Test
    fun `two alerts at the same time are one bar with the worst of them`() {
        val marks =
            marksOf(
                alert(start = 0, end = 60, severity = "warning"),
                alert(start = 20, end = 40, severity = "critical"),
            )

        assertEquals(
            listOf(
                mark(start = 0, end = 20, severity = Severity.WARNING),
                mark(start = 20, end = 40, severity = Severity.CRITICAL),
                mark(start = 40, end = 60, severity = Severity.WARNING),
            ),
            marks.alerts,
        )
    }

    @Test
    fun `a firing alert covers a pending one that is worse`() {
        val marks =
            marksOf(
                alert(start = 0, end = 60, isFiring = false, severity = "critical"),
                alert(start = 30, end = 90, severity = "info"),
            )

        assertEquals(
            listOf(
                mark(start = 0, end = 30, severity = Severity.CRITICAL, isFiring = false),
                mark(start = 30, end = 90, severity = Severity.INFO),
            ),
            marks.alerts,
        )
    }

    @Test
    fun `an alert that ended does not hide the ones that are still active`() {
        val marks =
            marksOf(
                alert(start = 5, end = 90, severity = "info"),
                alert(start = 0, end = 60, severity = "warning"),
                alert(start = 0, end = 10, severity = "critical"),
            )

        assertEquals(
            listOf(
                mark(start = 0, end = 10, severity = Severity.CRITICAL),
                mark(start = 10, end = 60, severity = Severity.WARNING),
                mark(start = 60, end = 90, severity = Severity.INFO),
            ),
            marks.alerts,
        )
    }

    @Test
    fun `equal alerts that touch or overlap are one bar`() {
        val marks =
            marksOf(
                alert(start = 0, end = 30),
                alert(start = 20, end = 50),
                alert(start = 50, end = 70),
                alert(start = 80, end = 90),
            )

        assertEquals(
            listOf(
                mark(start = 0, end = 70, severity = Severity.CRITICAL),
                mark(start = 80, end = 90, severity = Severity.CRITICAL),
            ),
            marks.alerts,
        )
    }

    @Test
    fun `an alert that was shorter than the step stays, unless another one covers it`() {
        assertEquals(
            listOf(mark(start = 10, end = 10, severity = Severity.CRITICAL)),
            marksOf(alert(start = 10, end = 10)).alerts,
        )
        assertEquals(
            listOf(mark(start = 0, end = 30, severity = Severity.CRITICAL)),
            marksOf(alert(start = 0, end = 30), alert(start = 10, end = 10)).alerts,
        )
    }

    @Test
    fun `an alert without an end is active until the end of the chart`() {
        assertEquals(
            listOf(mark(start = 150, end = 180, severity = Severity.NEUTRAL)),
            marksOf(alert(start = 150, severity = null)).alerts,
        )
    }

    @Test
    fun `an event outside the visible time has no mark and thus no strip`() {
        val marks =
            marksOf(
                annotation(start = -20, end = -10),
                annotation(start = -1),
                annotation(start = 200),
                alert(start = -30, end = -5),
            )

        assertEquals(EventMarks(), marks)
        assertEquals(0, marks.rows)
    }

    @Test
    fun `annotations and alerts have a row each`() {
        assertEquals(1, marksOf(annotation(start = 5)).rows)
        assertEquals(1, marksOf(alert(start = 5, end = 10)).rows)
        assertEquals(2, marksOf(annotation(start = -10, end = 10), alert(start = 5, end = 10)).rows)
    }

    private fun marksOf(vararg events: ChartEvent) = eventMarks(events.toList()).within(SAMPLE_RANGE.toWindow())

    private fun mark(
        start: Long,
        end: Long,
        severity: Severity,
        isFiring: Boolean = true,
    ) = AlertMark(start = time(start), end = time(end), isFiring = isFiring, severity = severity)

    private fun time(minutes: Long) = (SAMPLE_START + Duration.ofMinutes(minutes)).toEpochMilli()
}
