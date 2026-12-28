package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.benchWithResults
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.periodOf
import org.dr460nf1r3.dragoneye.core.dashboard.resolvedWith
import org.dr460nf1r3.dragoneye.core.dashboard.result
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class SnapshotWritingTest {
    @Test
    fun `keeps the result of a starred dashboard`() =
        runTest {
            val bench = benchWithResults()
            val resolved = bench.resolvedWith("a", isStarred = true)

            bench.viewer.panels(viewOf(resolved, "a")).last()
            runCurrent()

            val range = periodOf(start = START.minusSeconds(3_600), end = START)
            val expected =
                DashboardSnapshot(
                    takenAt = START,
                    resolved = resolved,
                    window = LAST_HOUR,
                    range = range,
                    panels = mapOf(PanelKey("a") to SnapshotPanel(result(1.0), range, START)),
                )
            assertEquals(expected, bench.snapshot())
        }

    @Test
    fun `keeps nothing of a dashboard without a star`() =
        runTest {
            val bench = benchWithResults()

            bench.viewer.panels(viewOf(bench.resolvedWith("a", isStarred = false), "a")).last()

            assertNull(bench.snapshot())
        }

    @Test
    fun `a failed refresh does not replace the snapshot`() =
        runTest {
            val bench = benchWithResults()
            val view = viewOf(bench.resolvedWith("a", isStarred = true), "a")
            bench.viewer.panels(view).last()
            runCurrent()
            val before = bench.snapshot()

            advanceTimeBy(1.minutes)
            bench.panels.answer = { Outcome.Failure(StackError.Unreachable) }
            bench.viewer.panels(view).last()

            assertEquals(before, bench.snapshot())
        }

    /** A panel that has no new answer keeps its own time. */
    @Test
    fun `what one panel loses stays from the snapshot before`() =
        runTest {
            val bench = benchWithResults()
            val resolved = bench.resolvedWith("a", "b", isStarred = true)
            bench.catalog.dashboards += resolved.dashboard
            bench.viewer.panels(viewOf(resolved, "a", "b")).last()
            advanceTimeBy(60.minutes)
            bench.results.forget(SAMPLE_PROFILE.id, ProfileEnd.SESSION_ENDED)
            bench.viewer.open(SAMPLE_PROFILE, "node").last()
            bench.panels.answer = { request ->
                if (request.targets.first().expression == "a") {
                    Outcome.Success(result(2.0))
                } else {
                    Outcome.Failure(StackError.Server(502, null))
                }
            }
            bench.viewer.panels(viewOf(resolved, "a", "b")).last()
            advanceTimeBy(61.seconds)

            val now = START.plusSeconds(3_600)
            val times = bench.snapshot()?.run { panels.mapValues { it.value.readAt } }
            assertEquals(mapOf(PanelKey("a") to now, PanelKey("b") to START), times)
            assertEquals(now, bench.snapshot()?.takenAt)
        }

    @Test
    fun `keeps the time that the user chose`() =
        runTest {
            val bench = benchWithResults()
            val window = TimeWindow(from = "now-6h", to = "now")
            val view = viewOf(bench.resolvedWith("a", isStarred = true), "a").copy(window = window)
            bench.viewer.panels(view).last()
            runCurrent()

            assertEquals(window, bench.snapshot()?.window)
            assertEquals(START.minusSeconds(21_600), bench.snapshot()?.run { range.start })
        }
}
