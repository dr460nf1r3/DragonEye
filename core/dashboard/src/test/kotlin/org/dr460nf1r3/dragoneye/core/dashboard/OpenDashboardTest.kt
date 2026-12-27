package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

class OpenDashboardTest {
    private val node = dashboard()
    private val snapshot =
        DashboardSnapshot(
            takenAt = START.minusSeconds(60),
            resolved = ResolvedDashboard(node, variables = emptyList(), rows = emptyList()),
            range = periodOf(start = START.minusSeconds(120), end = START),
            panels = mapOf(PanelKey("1") to result(1.0)),
        )

    @Test
    fun `gives the dashboard of the stack and not the snapshot`() =
        runTest {
            val bench = benchWithSnapshot(this)
            bench.catalog.dashboards += node

            assertEquals(Outcome.Success(OpenDashboard.Live(node)), bench.viewer.open(SAMPLE_PROFILE, "node"))
        }

    @Test
    fun `gives the snapshot when nothing answers for the stack`() =
        runTest {
            listOf(StackError.Unreachable, StackError.Server(status = 502, message = null)).forEach { error ->
                val bench = benchWithSnapshot(this)
                bench.catalog.error = error

                val expected = Outcome.Success(OpenDashboard.Snapshot(snapshot))
                assertEquals(expected, bench.viewer.open(SAMPLE_PROFILE, "node"))
            }
        }

    @Test
    fun `gives the error when the user can correct it`() =
        runTest {
            listOf(StackError.SignedOut, StackError.LocalNetworkBlocked, StackError.NotFound).forEach { error ->
                val bench = benchWithSnapshot(this)
                bench.catalog.error = error

                assertEquals(Outcome.Failure(error), bench.viewer.open(SAMPLE_PROFILE, "node"))
            }
        }

    @Test
    fun `gives the error when there is no snapshot`() =
        runTest {
            val bench = benchWithSnapshot(this)
            bench.catalog.error = StackError.Unreachable

            assertEquals(Outcome.Failure(StackError.Unreachable), bench.viewer.open(SAMPLE_PROFILE, "other"))
        }

    private suspend fun benchWithSnapshot(test: TestScope) =
        EngineBench(test).apply { snapshots.write(SAMPLE_PROFILE.id, snapshot) }
}
