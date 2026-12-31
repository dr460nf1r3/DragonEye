package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

private val SIGNED_OUT = Reading<Nothing>(last = null, problem = ReadProblem.SIGNED_OUT)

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
            bench.server.error = StackError.Unreachable

            bench.alerts.alerts(HOME)

            val counts = AlertCounts(mapOf(AlertSeverity.CRITICAL to 1))
            assertEquals(readAt(counts).copy(problem = ReadProblem.UNREACHABLE), bench.state.alerts[HOME.id])
            assertEquals(2, bench.display.redraws)
        }

    /** The file is not encrypted. The line can be there from a time before the dashboard or the app changed. */
    @Test
    fun `a panel with log lines leaves nothing in the file, also not the value before`() =
        runTest {
            val line = StatValue(name = null, text = "msg=\"disk almost full\"", meaning = null)
            val old = readAt(StatValues(title = "Last line", values = listOf(line)))
            val bench = SurfaceBench(SurfaceState(widgets = mapOf(1 to HOME_CPU), stats = mapOf(1 to old)))
            bench.pass(minutes = 15)
            bench.panels.values = null

            assertTrue("Another attempt has the same result", bench.refresh.refresh())

            assertEquals(mapOf(1 to Reading<StatValues>(problem = ReadProblem.CONFIDENTIAL)), bench.state.stats)
            assertFalse("disk almost full" in Json.encodeToString(bench.state))
        }

    @Test
    fun `a chart with log lines leaves nothing in the file, also not the chart before`() =
        runTest {
            val old = readAt(StoredChart("disk almost full"))
            val bench = SurfaceBench(SurfaceState(widgets = mapOf(1 to HOME_CHART), charts = mapOf(1 to old)))
            bench.pass(minutes = 15)
            bench.panels.chart = null

            assertTrue("Another attempt has the same result", bench.refresh.refresh())

            assertEquals(mapOf(1 to Reading<StoredChart>(problem = ReadProblem.CONFIDENTIAL)), bench.state.charts)
        }

    /** The value before can be from a time when the app calculated without the transformation. */
    @Test
    fun `a panel that the app cannot calculate leaves no value`() =
        runTest {
            val old = readAt(StatValues(title = "CPU", values = emptyList()))
            val bench = SurfaceBench(SurfaceState(widgets = mapOf(1 to HOME_CPU), stats = mapOf(1 to old)))
            bench.pass(minutes = 15)
            bench.panels.error = StackError.TransformationsMissing(listOf("spatial"))

            assertTrue("Another attempt has the same result", bench.refresh.refresh())

            assertEquals(mapOf(1 to Reading<StatValues>(problem = ReadProblem.UNSUPPORTED)), bench.state.stats)
        }

    @Test
    fun `the end of a session deletes the counts, because nobody knows who looks at them`() =
        runTest {
            bench.alerts.alerts(HOME)
            bench.server.error = StackError.SignedOut

            bench.alerts.alerts(HOME)

            assertEquals(SIGNED_OUT, bench.state.alerts[HOME.id])
        }

    @Test
    fun `a sign-out deletes the values of its profile only, and the widgets say it`() =
        runTest {
            val office = HOME_CPU.copy(profile = OFFICE.id)
            val old =
                SurfaceState(
                    widgets = mapOf(1 to HOME_CPU, 2 to office, 3 to HOME_ALERTS, 4 to HOME_CHART),
                    alerts = mapOf(HOME.id to readAt(TWO_CRITICAL), OFFICE.id to readAt(TWO_CRITICAL)),
                    stats = mapOf(1 to readAt(CPU), 2 to readAt(CPU)),
                    charts = mapOf(4 to readAt(CPU_CHART)),
                )
            val signedIn = SurfaceBench(old)

            signedIn.readings.forget(HOME.id, ProfileEnd.SIGNED_OUT)

            val expected =
                old.copy(
                    alerts = old.alerts + (HOME.id to SIGNED_OUT),
                    stats = old.stats + (1 to SIGNED_OUT),
                    charts = mapOf(4 to SIGNED_OUT),
                )
            assertEquals(expected, signedIn.state)
            assertEquals(1, signedIn.display.redraws)
        }

    /** The store hides the value of the user who left, so the widget must be drawn again. */
    @Test
    fun `a full storage is a failure, and the widgets are drawn all the same`() =
        runTest {
            val bench = SurfaceBench(SurfaceState(alerts = mapOf(HOME.id to readAt(TWO_CRITICAL))))
            bench.store.isFull = true

            val deleted = bench.readings.forget(HOME.id, ProfileEnd.SIGNED_OUT)

            assertEquals(Outcome.Failure(StackError.StorageFailed) to 1, deleted to bench.display.redraws)
        }

    @Test
    fun `a removed profile and another Grafana leave no value`() =
        runTest {
            listOf(ProfileEnd.DELETED, ProfileEnd.MOVED).forEach { end ->
                val old =
                    SurfaceState(
                        widgets = mapOf(1 to HOME_CPU, 2 to HOME_CHART),
                        alerts = mapOf(HOME.id to readAt(TWO_CRITICAL), OFFICE.id to readAt(TWO_CRITICAL)),
                        stats = mapOf(1 to readAt(CPU)),
                        charts = mapOf(2 to readAt(CPU_CHART)),
                    )
                val moved = SurfaceBench(old)

                moved.readings.forget(HOME.id, end)

                val expected = old.copy(alerts = old.alerts - HOME.id, stats = emptyMap(), charts = emptyMap())
                assertEquals(expected, moved.state)
            }
        }

    @Test
    fun `an answer that comes after the sign-out is not stored`() =
        runTest {
            val both = SurfaceBench(SurfaceState(widgets = mapOf(1 to HOME_CPU, 2 to HOME_ALERTS)))
            both.panels.whileReading = { both.logins.signedOut += HOME.id }

            both.refresh.refresh()
            both.pass(minutes = 15)
            both.alerts.alerts(HOME)

            assertEquals(mapOf(HOME.id to SIGNED_OUT), both.state.alerts)
            assertEquals(mapOf(1 to SIGNED_OUT), both.state.stats)
        }

    @Test
    fun `an answer of the Grafana that the profile had before is not stored`() =
        runTest {
            val moving = SurfaceBench(SurfaceState(widgets = mapOf(1 to HOME_CPU)))
            moving.panels.whileReading = { moving.profiles.save(HOME.copy(grafanaUrl = "https://other.example.org")) }

            moving.refresh.refresh()

            assertEquals(emptyMap<Any, Any>(), moving.state.stats)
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
