package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PanelReaderTest {
    private val TestScope.bench get() = EngineBench(this)

    private fun EngineBench.reader(test: TestScope) =
        LivePanelReader(
            catalog = catalog,
            viewer = viewer,
            queries = panels,
            requests = requests,
            periods = DashboardPeriods(SchedulerClock(test), zone),
            device = zone,
        )

    @Test
    fun `runs only the query of the panel and leaves the snapshot of the dashboard alone`() =
        runTest {
            val bench = bench
            bench.catalog.dashboards +=
                dashboard(rowOf(panel("a", expression = "up"), panel("b", expression = "down")), isStarred = true)
            bench.panels.answer = { Outcome.Success(result(3.0)) }

            val reading = bench.reader(this).read(SAMPLE_PROFILE, "node", PanelKey("b"))

            val value = (reading as Outcome.Success).value
            assertEquals(PanelKey("b") to result(3.0), value.panel.key to value.data)
            assertEquals(
                listOf("down"),
                bench.panels.requests
                    .flatMap { it.targets }
                    .map { it.expression },
            )
            assertNull(bench.snapshots.read(SAMPLE_PROFILE.id, "node"))
        }

    @Test
    fun `a panel that the dashboard lost is not found`() =
        runTest {
            val bench = bench
            bench.catalog.dashboards += dashboard(rowOf(panel("a")))

            assertEquals(
                Outcome.Failure(StackError.NotFound),
                bench.reader(this).read(SAMPLE_PROFILE, "node", PanelKey("b")),
            )
        }

    @Test
    fun `gives an outage and not an old snapshot`() =
        runTest {
            val bench = bench
            bench.catalog.error = StackError.Unreachable

            assertEquals(Outcome.Failure(StackError.Unreachable), bench.reader(this).panels(SAMPLE_PROFILE, "node"))
        }
}
