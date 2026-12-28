package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class SurfaceReadingsTest {
    private val bench = SurfaceBench(SurfaceState(widgets = mapOf(1 to HOME_ALERTS)))

    @Test
    fun `an answer that another part of the app reads updates the widgets`() =
        runTest {
            bench.server.alerts += listOf(alertOf("warning"), alertOf("critical"))

            bench.alerts.alerts(HOME)

            val counts = AlertCounts(mapOf(AlertSeverity.CRITICAL to 1, AlertSeverity.WARNING to 1))
            assertEquals(mapOf(HOME.id to readAt(counts)), bench.state.alerts)
            assertEquals(1, bench.display.redraws)
            assertEquals(Duration.ofMinutes(30), bench.work.redrawWait)
        }

    @Test
    fun `the counts of a profile that no surface shows are not stored`() =
        runTest {
            bench.alerts.alerts(OFFICE)

            assertEquals(emptyMap<Any, Any>(), bench.state.alerts)
            assertEquals(0, bench.display.redraws)
        }

    @Test
    fun `a failure keeps the last counts and their time`() =
        runTest {
            bench.server.alerts += alertOf("critical")
            bench.alerts.alerts(HOME)
            bench.pass(minutes = 15)
            bench.server.error = StackError.SignedOut

            bench.alerts.alerts(HOME)

            val counts = AlertCounts(mapOf(AlertSeverity.CRITICAL to 1))
            assertEquals(readAt(counts).copy(problem = ReadProblem.SIGNED_OUT), bench.state.alerts[HOME.id])
            assertEquals(2, bench.display.redraws)
        }

    @Test
    fun `the same counts do not draw the widgets again until their time is old`() =
        runTest {
            bench.alerts.alerts(HOME)
            bench.pass(minutes = 1)
            bench.alerts.alerts(HOME)
            assertEquals(1, bench.display.redraws)

            bench.pass(minutes = 1)
            bench.alerts.alerts(HOME)
            assertEquals(2, bench.display.redraws)

            bench.server.alerts += alertOf("critical")
            bench.alerts.alerts(HOME)
            assertEquals(3, bench.display.redraws)
        }
}
