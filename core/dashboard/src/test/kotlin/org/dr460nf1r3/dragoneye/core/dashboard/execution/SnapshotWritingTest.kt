package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.benchWithResults
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.failOn
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.periodOf
import org.dr460nf1r3.dragoneye.core.dashboard.resolvedWith
import org.dr460nf1r3.dragoneye.core.dashboard.result
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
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

    /** A panel without a query is always ready, and that says nothing about the others. */
    @Test
    fun `a failed round for another time does not replace the kept panels`() =
        runTest {
            val bench = benchWithResults()
            val row = rowOf(panel("text", expression = ""), panel("a"))
            val view = viewOf(bench.resolve(dashboard(row, isStarred = true)), "text", "a")
            bench.show(view)
            val before = bench.snapshot()

            bench.panels.answer = { Outcome.Failure(StackError.Unreachable) }
            bench.show(view.copy(window = SIX_HOURS))

            assertEquals(setOf(PanelKey("a")), before?.run { panels.keys })
            assertEquals(before, bench.snapshot())
        }

    @Test
    fun `another time replaces the kept panels only when none is lost to an outage`() =
        runTest {
            val bench = benchWithResults()
            val view = bench.showTwoPanels()
            val before = bench.snapshot()

            bench.failOn("b", StackError.Server(502, null))
            bench.show(view.copy(window = SIX_HOURS))
            assertEquals(before, bench.snapshot())

            bench.failOn("b", StackError.QueryFailed("parse error"))
            bench.show(view.copy(window = SIX_HOURS))
            assertEquals(SIX_HOURS, bench.snapshot()?.window)
            assertEquals(setOf(PanelKey("a")), bench.snapshot()?.run { panels.keys })
        }

    @Test
    fun `a panel that changed in Grafana does not cost the others their result`() =
        runTest {
            val bench = benchWithResults()
            bench.showTwoPanels()

            bench.failOn("a", StackError.Unreachable)
            val changed = dashboard(rowOf(panel("a"), panel("b", title = "New")), isStarred = true)
            bench.show(viewOf(bench.resolve(changed), "a", "b"))

            val times = bench.snapshot()?.run { panels.values.map { it.readAt } }
            assertEquals(listOf(START, START.plusSeconds(120)), times)
        }

    @Test
    fun `deletes the result of a panel that the user must not see`() =
        runTest {
            val bench = benchWithResults()
            val view = bench.showTwoPanels()

            bench.failOn("a", StackError.Forbidden(null), others = Outcome.Failure(StackError.Unreachable))
            bench.show(view)

            assertEquals(mapOf(PanelKey("b") to START), bench.snapshot()?.run { panels.mapValues { it.value.readAt } })
            assertEquals(START, bench.snapshot()?.takenAt)
            assertEquals(setOf(PanelKey("b")), bench.results.session(view)?.run { results.keys })
        }

    private suspend fun EngineBench.showTwoPanels(): DashboardView =
        viewOf(resolvedWith("a", "b", isStarred = true), "a", "b").also { show(it) }

    // The next one comes after the pause of the writer.
    private suspend fun EngineBench.show(view: DashboardView) {
        viewer.panels(view).last()
        writer.flush()
        delay(2.minutes)
    }

    private companion object {
        val SIX_HOURS = TimeWindow(from = "now-6h", to = "now")
    }
}
