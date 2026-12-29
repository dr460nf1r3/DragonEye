package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.benchWithResults
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.LokiOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.resolvedWith
import org.dr460nf1r3.dragoneye.core.dashboard.result
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.target
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class PanelFillTest {
    @Test
    fun `queries the hidden panels after the visible ones, two at the same time`() =
        runTest {
            val bench = benchWithResults()
            bench.panels.answer = {
                delay(1.seconds)
                Outcome.Success(result(1.0))
            }
            show(bench, viewOf(bench.resolvedWith("a", "b", "c", "d", "e", isStarred = true), "d"))
            runCurrent()
            assertEquals(listOf("d"), bench.asked())

            advanceTimeBy(1.seconds)
            runCurrent()
            assertEquals(listOf("d", "a", "b"), bench.asked())

            advanceTimeBy(130.seconds)
            assertEquals(listOf("d", "a", "b", "c", "e"), bench.asked())
            assertEquals(5, bench.snapshot()?.run { panels.size })
        }

    @Test
    fun `a dashboard without a star has no fill`() =
        runTest {
            val bench = benchWithResults()
            show(bench, viewOf(bench.resolvedWith("a", "b"), "a"))
            advanceTimeBy(1.minutes)

            assertEquals(listOf("a"), bench.asked())
        }

    @Test
    fun `runs again after 15 minutes, or at once for another time`() =
        runTest {
            val bench = benchWithResults()
            val view = showRefreshed(bench, bench.resolvedWith("a", "b", isStarred = true))
            advanceTimeBy(14.minutes)
            assertEquals(1, bench.asked().count { it == "b" })

            advanceTimeBy(2.minutes)
            assertEquals(2, bench.asked().count { it == "b" })

            show(bench, view.copy(window = TimeWindow(from = "now-6h", to = "now")))
            runCurrent()
            assertEquals(3, bench.asked().count { it == "b" })
        }

    @Test
    fun `runs again also after the clock of the phone went back`() =
        runTest {
            val bench = benchWithResults()
            showRefreshed(bench, bench.resolvedWith("a", "b", isStarred = true))
            advanceTimeBy(1.seconds)
            bench.clock.offset = Duration.ofHours(-1)
            advanceTimeBy(16.minutes)

            assertEquals(2, bench.asked().count { it == "b" })
        }

    @Test
    fun `a visible panel goes first`() =
        runTest {
            val bench = benchWithResults()
            bench.panels.answer = { request ->
                delay(if (request.targets.first().expression == "a") 5.seconds else 8.seconds)
                Outcome.Success(result(1.0))
            }
            val keys = arrayOf("a", "b", "c", "d", "e")
            show(bench, viewOf(bench.resolvedWith(*keys, isStarred = true), "a", refresh = 6.seconds))
            advanceTimeBy(15.9.seconds)
            assertEquals(listOf("a", "b", "c", "a"), bench.asked())

            advanceTimeBy(0.2.seconds)
            assertEquals(listOf("a", "b", "c", "a", "d", "e"), bench.asked())
        }

    @Test
    fun `leaves out what can show log lines, and everything after the first 100 panels`() =
        runTest {
            val bench = benchWithResults()
            val lines = target("{job=\"node\"}").copy(loki = LokiOptions(maxLines = 40))
            val table = panel("table").copy(targets = listOf(lines))
            val rows = rowOf(table, *Array(120) { panel("$it") })
            show(bench, viewOf(bench.resolve(dashboard(rows, isStarred = true)), "0"))
            advanceTimeBy(1.minutes)

            assertEquals(List(100) { "$it" }, bench.asked())
        }

    @Test
    fun `an outage ends the fill, and another error does not`() =
        runTest {
            listOf(StackError.Unreachable to 2, StackError.Server(500, null) to 5).forEach { (error, count) ->
                val bench = benchWithResults()
                val view = viewOf(bench.resolvedWith("a", "b", "c", "d", "e", isStarred = true))
                bench.panels.answer = {
                    delay(1.seconds)
                    Outcome.Failure(error)
                }
                show(bench, view)
                advanceTimeBy(1.minutes)

                assertEquals("$error", count, bench.asked().size)
            }
        }

    @Test
    fun `stops when the user leaves the dashboard`() =
        runTest {
            val bench = benchWithResults()
            bench.panels.answer = {
                delay(1.seconds)
                Outcome.Success(result(1.0))
            }
            val view = viewOf(bench.resolvedWith("a", "b", "c", "d", isStarred = true), "a")
            val screen = launch { bench.viewer.panels(view).last() }
            advanceTimeBy(1.5.seconds)
            screen.cancel()
            advanceTimeBy(1.minutes)

            assertEquals(listOf("a", "b", "c"), bench.asked())
        }

    private fun TestScope.showRefreshed(
        bench: EngineBench,
        resolved: ResolvedDashboard,
    ): DashboardView = viewOf(resolved, "a", refresh = 1.minutes).also { show(bench, it) }

    private fun TestScope.show(
        bench: EngineBench,
        view: DashboardView,
    ) {
        backgroundScope.launch { bench.viewer.panels(view).last() }
    }

    private fun EngineBench.asked() = panels.requests.map { it.targets.first().expression }
}
