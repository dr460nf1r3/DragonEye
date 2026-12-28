package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.kept.KEPT_DASHBOARD
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotPanel
import org.dr460nf1r3.dragoneye.core.kept.FeedReading
import org.dr460nf1r3.dragoneye.core.kept.KeptEntry
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

class OpenDashboardTest {
    private val node = dashboard()
    private val range = periodOf(start = START.minusSeconds(120), end = START)
    private val snapshot =
        DashboardSnapshot(
            takenAt = START.minusSeconds(60),
            resolved = ResolvedDashboard(node, variables = emptyList(), rows = emptyList()),
            window = LAST_HOUR,
            range = range,
            panels = mapOf(PanelKey("1") to SnapshotPanel(result(1.0), range, START.minusSeconds(60))),
        )
    private val saved = Dated(OpenDashboard.Snapshot(snapshot), snapshot.takenAt)

    @Test
    fun `gives the snapshot while the stack does not answer, and then its dashboard`() =
        runTest {
            val bench = benchWithSnapshot(this)
            bench.catalog.dashboards += node

            val live = FeedReading(Dated(OpenDashboard.Live(node), START))
            val readings = bench.viewer.open(SAMPLE_PROFILE, "node").toList()
            assertEquals(live, readings.last())
            assertEquals(null, readings.first().problem)
        }

    @Test
    fun `an error keeps the snapshot and has its reason`() =
        runTest {
            val errors = listOf(StackError.Unreachable, StackError.Server(500, null), StackError.UntrustedCertificate)
            errors.forEach { error ->
                assertEquals(FeedReading(saved, problem = error), answerAfter(this, error))
            }
        }

    @Test
    fun `an unknown user or a user without the right sees no snapshot`() =
        runTest {
            listOf(StackError.SignedOut, StackError.Forbidden(null), StackError.NotFound).forEach { error ->
                assertEquals(FeedReading<OpenDashboard>(problem = error), answerAfter(this, error))
            }
        }

    private suspend fun answerAfter(
        test: TestScope,
        error: StackError,
    ): FeedReading<OpenDashboard> {
        val bench = benchWithSnapshot(test)
        bench.catalog.error = error
        return bench.viewer.open(SAMPLE_PROFILE, "node").last()
    }

    private suspend fun benchWithSnapshot(test: TestScope) =
        EngineBench(test).apply {
            kept.write(SAMPLE_PROFILE, KeptEntry(KEPT_DASHBOARD, "node", Dated(snapshot, snapshot.takenAt)))
        }
}
