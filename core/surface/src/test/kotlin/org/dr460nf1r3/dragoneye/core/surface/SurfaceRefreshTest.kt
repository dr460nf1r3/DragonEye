package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SurfaceRefreshTest {
    private val memory = HOME_CPU.copy(panel = PanelKey("8"))

    private val SurfaceState.hasNoPanel: Boolean get() = stats.isEmpty() && charts.isEmpty()

    @Test
    fun `reads the counts of the widgets and of the active profile for the tile`() =
        assertReadsBothProfiles(SurfaceState(widgets = mapOf(1 to WidgetChoice.Alerts(OFFICE.id)), hasTile = true))

    @Test
    fun `reads each profile for the watch, also without a widget`() =
        assertReadsBothProfiles(SurfaceState(hasWatch = true))

    @Test
    fun `does not read counts again that the notifications have read`() =
        runTest {
            val bench = SurfaceBench(SurfaceState(widgets = mapOf(1 to HOME_ALERTS)))
            bench.alerts.groups(HOME)
            bench.pass(minutes = 9)
            bench.server.alerts += alertOf("critical")

            bench.refresh.refresh()
            assertEquals(0, bench.total())

            bench.pass(minutes = 6)
            bench.refresh.refresh()
            assertEquals(1, bench.total())
        }

    @Test
    fun `reads a panel one time for all its widgets`() =
        runTest {
            val widgets = mapOf(1 to HOME_CPU, 2 to HOME_CPU, 3 to memory, 4 to HOME_CHART)
            val bench = SurfaceBench(SurfaceState(widgets = widgets))
            bench.panels.values = CPU
            bench.panels.chart = CPU_CHART

            bench.refresh.refresh()

            assertEquals(listOf(HOME_CPU, memory, HOME_CHART), bench.panels.reads)
            assertEquals(List(3) { readAt(CPU) }, listOf(1, 2, 3).map(bench.state.stats::get))
            assertEquals(mapOf(4 to readAt(CPU_CHART)), bench.state.charts)
        }

    @Test
    fun `reads and keeps no panel while the app lock is on`() =
        runTest {
            val bench =
                SurfaceBench(
                    SurfaceState(
                        widgets = mapOf(1 to HOME_CPU, 2 to HOME_CHART),
                        stats = mapOf(1 to readAt(CPU)),
                        charts = mapOf(2 to readAt(CPU_CHART)),
                    ),
                )
            bench.lock.setEnabled(true)
            bench.pass(minutes = 15)

            assertTrue(bench.refresh.refresh())

            assertEquals(emptyList<Any>(), bench.panels.reads)
            assertTrue(bench.state.hasNoPanel)
        }

    @Test
    fun `keeps no value that arrives after the user turned the app lock on`() =
        runTest {
            listOf(HOME_CPU, HOME_CHART).forEach { choice ->
                val bench = SurfaceBench(SurfaceState(widgets = mapOf(1 to choice)))
                bench.panels.whileReading = { bench.lock.setEnabled(true) }

                bench.refresh.refresh()

                assertEquals(listOf(choice), bench.panels.reads)
                assertTrue(bench.state.hasNoPanel)
            }
        }

    @Test
    fun `only a failure that can pass is worth another attempt`() =
        runTest {
            val bench = SurfaceBench(SurfaceState(widgets = mapOf(1 to HOME_CPU, 2 to HOME_ALERTS)))
            bench.panels.error = StackError.Unreachable
            assertFalse(bench.refresh.refresh())

            bench.panels.error = StackError.NotFound
            assertTrue(bench.refresh.refresh())

            bench.pass(minutes = 15)
            bench.server.error = StackError.Server(status = 502, message = null)
            assertFalse(bench.refresh.refresh())
        }

    @Test
    fun `an outage of a chart is worth another attempt`() =
        runTest {
            val bench = SurfaceBench(SurfaceState(widgets = mapOf(1 to HOME_CHART)))
            bench.panels.error = StackError.Unreachable
            assertFalse(bench.refresh.refresh())
        }

    @Test
    fun `the old problem of a profile that no surface shows is not worth an attempt`() =
        runTest {
            val old = Reading<AlertCounts>(problem = ReadProblem.UNREACHABLE)
            val bench = SurfaceBench(SurfaceState(widgets = mapOf(1 to HOME_ALERTS), alerts = mapOf(OFFICE.id to old)))

            assertTrue(bench.refresh.refresh())
        }

    @Test
    fun `the tile is due without counts, after a failure and with old counts`() =
        runTest {
            val bench = SurfaceBench(SurfaceState(hasTile = true))
            assertTrue(bench.refresh.isTileDue())

            bench.refresh.refresh()
            assertFalse(bench.refresh.isTileDue())

            bench.pass(minutes = 15)
            assertTrue(bench.refresh.isTileDue())

            bench.profiles.save(HOME.copy(alertmanagerUid = null))
            assertFalse(bench.refresh.isTileDue())
        }

    private fun SurfaceBench.total() =
        state.alerts
            .getValue(HOME.id)
            .last
            ?.run { value.total }

    private fun assertReadsBothProfiles(state: SurfaceState) =
        runTest {
            val bench = SurfaceBench(state)

            assertTrue(bench.refresh.refresh())

            assertEquals(setOf(HOME.id, OFFICE.id), bench.state.alerts.keys)
        }
}
