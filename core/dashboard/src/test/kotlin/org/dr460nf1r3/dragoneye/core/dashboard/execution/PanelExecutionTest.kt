package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.periodOf
import org.dr460nf1r3.dragoneye.core.dashboard.result
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class PanelExecutionTest {
    @Test
    fun `queries only the visible panels and shows that they load`() =
        runTest {
            val bench = EngineBench(this)

            val states = bench.viewer.panels(viewOf(bench.resolvedWith("a", "b", "c"), "a", "c", "gone")).toList()

            assertEquals(mapOf(key("a") to PanelState.Loading, key("c") to PanelState.Loading), states.first())
            assertEquals(setOf("a", "c"), bench.expressions().toSet())
            assertEquals(setOf(key("a"), key("c")), states.last().keys)
        }

    @Test
    fun `one failed panel does not stop the others`() =
        runTest {
            val bench = EngineBench(this)
            val error = StackError.Server(status = 500, message = "broken")
            bench.panels.answer = { if (it.name() == "a") Outcome.Failure(error) else Outcome.Success(result(1.0)) }

            val states = bench.viewer.panels(viewOf(bench.resolvedWith("a", "b"), "a", "b")).last()

            assertEquals(setOf(key("a"), key("b")), states.keys)
            assertEquals(PanelState.Failed(error), states[key("a")])
            val ready = states.getValue(key("b")) as PanelState.Ready
            assertEquals(result(1.0), ready.data)
            assertEquals(periodOf(start = START.minusSeconds(3_600), end = START), ready.range)
            assertEquals(START, ready.readAt)
        }

    @Test
    fun `shows a fast panel before a slow one has its answer`() =
        runTest {
            val bench = EngineBench(this)
            val slow = CompletableDeferred<Unit>()
            bench.panels.answer = { request ->
                if (request.name() == "a") slow.await()
                Outcome.Success(result(1.0))
            }

            val shown = collect(bench, viewOf(bench.resolvedWith("a", "b"), "a", "b"))
            runCurrent()

            assertEquals(PanelState.Loading, shown.last()[key("a")])
            assertEquals(1.0, shown.last().numberOf("b"))
        }

    @Test
    fun `runs four queries at once`() =
        runTest {
            val bench = EngineBench(this)
            val keys = List(9) { "$it" }.toTypedArray()
            bench.panels.answer = {
                delay(1_000)
                Outcome.Success(result(1.0))
            }

            collect(bench, viewOf(bench.resolvedWith(*keys), *keys))

            runCurrent()
            assertEquals(4, bench.panels.requests.size)
            advanceTimeBy(1_001)
            assertEquals(8, bench.panels.requests.size)
        }

    @Test
    fun `a panel without a query is ready at once`() =
        runTest {
            val bench = EngineBench(this)
            val notes = panel("notes").copy(content = PanelContent.Unsupported("live"))
            val resolved =
                bench
                    .resolve(
                        dashboard(rowOf(panel("empty").copy(targets = emptyList()), notes)),
                    )

            val states = bench.viewer.panels(viewOf(resolved, "empty", "notes")).toList()

            val empty = PanelData(frames = emptyList(), errors = emptyMap())
            assertEquals(listOf(empty, empty), states.single().values.map { (it as PanelState.Ready).data })
            assertEquals(0, bench.panels.requests.size)
        }

    @Test
    fun `queries again at each refresh for the current period and keeps the old result until then`() =
        runTest {
            val bench = EngineBench(this)
            bench.panels.answer = {
                Outcome.Success(
                    result(
                        bench.panels.requests.size
                            .toDouble(),
                    ),
                )
            }

            val shown = collect(bench, viewOf(bench.resolvedWith("a"), "a", refresh = 10.seconds))
            advanceTimeBy(20_001)

            assertEquals(listOf(null, 1.0, 2.0, 3.0), shown.map { it.numberOf("a") })
            assertEquals(
                listOf(0L, 10L, 20L),
                bench.panels.requests.map { it.range.end.epochSecond - START.epochSecond },
            )
        }

    @Test
    fun `a slow answer never replaces a newer one`() =
        runTest {
            val bench = EngineBench(this)
            bench.panels.answer = {
                val number = bench.panels.requests.size
                if (number == 1) delay(25_000)
                Outcome.Success(result(number.toDouble()))
            }

            val shown = collect(bench, viewOf(bench.resolvedWith("a"), "a", refresh = 10.seconds))
            advanceTimeBy(60_000)

            val numbers = shown.mapNotNull { it.numberOf("a") }
            assertEquals(numbers.sorted(), numbers)
            assertEquals(listOf(1.0), numbers.take(1))
        }

    @Test
    fun `tries a failed panel again at the next refresh`() =
        runTest {
            val bench = EngineBench(this)
            bench.panels.answer = {
                if (bench.panels.requests.size ==
                    1
                ) {
                    Outcome.Failure(StackError.Unreachable)
                } else {
                    Outcome.Success(result(2.0))
                }
            }

            val shown = collect(bench, viewOf(bench.resolvedWith("a"), "a", refresh = 10.seconds))
            advanceTimeBy(10_001)

            assertEquals(2.0, shown.last().numberOf("a"))
        }

    @Test
    fun `stops the running query and the refresh when nobody collects`() =
        runTest {
            val bench = EngineBench(this)
            var stopped = 0
            bench.panels.answer = {
                try {
                    awaitCancellation()
                } finally {
                    stopped++
                }
            }
            val view = viewOf(bench.resolvedWith("a"), "a", refresh = 10.seconds)

            val collector = launch { bench.viewer.panels(view).collect {} }
            runCurrent()
            collector.cancel()
            advanceTimeBy(60_000)

            assertEquals(1, stopped)
            assertEquals(1, bench.panels.requests.size)
        }

    @Test
    fun `queries only the new panel when the user scrolls or the width changes a little`() =
        runTest {
            val bench = EngineBench(this)
            val resolved = bench.resolvedWith("a", "b")
            bench.panels.answer = { Outcome.Success(result(1.0)) }
            bench.viewer.panels(viewOf(resolved, "a", width = 1_010)).last()
            bench.panels.requests.clear()

            val states = bench.viewer.panels(viewOf(resolved, "a", "b", width = 1_090)).toList()

            assertEquals(1.0, states.first().numberOf("a"))
            assertEquals(listOf("b"), bench.expressions())
        }

    @Test
    fun `queries all panels again when the screen asks for the same view again`() =
        runTest {
            val bench = EngineBench(this)
            val view = viewOf(bench.resolvedWith("a"), "a")

            repeat(2) { bench.viewer.panels(view).last() }

            assertEquals(listOf("a", "a"), bench.expressions())
        }

    /** The clock of the phone goes back, so it cannot say how old the result is. */
    @Test
    fun `queries a panel again when its result is old, has other values or another width`() =
        runTest {
            val bench = EngineBench(this)
            val resolved = bench.resolvedWith("a", "b")
            bench.viewer.panels(viewOf(resolved, "a")).last()

            bench.clock.offset = Duration.ofHours(-1)
            advanceTimeBy(5.minutes)
            bench.viewer.panels(viewOf(resolved, "a", "b")).last()
            assertEquals(listOf("a", "a", "b"), bench.expressions())

            bench.viewer.panels(viewOf(resolved, "a", width = 2_000)).last()
            assertEquals("a", bench.expressions().drop(3).single())

            val other = resolved.copy(dashboard = resolved.dashboard.copy(title = "Other"))
            val states = bench.viewer.panels(viewOf(other, "a", width = 1_950)).toList()
            assertEquals(PanelState.Loading, states.first()[key("a")])
        }

    private fun TestScope.collect(
        bench: EngineBench,
        view: DashboardView,
    ): List<Map<PanelKey, PanelState>> {
        val shown = mutableListOf<Map<PanelKey, PanelState>>()
        backgroundScope.launch { bench.viewer.panels(view).collect(shown::add) }
        return shown
    }

    private suspend fun EngineBench.resolvedWith(vararg keys: String): ResolvedDashboard =
        resolve(dashboard(rowOf(*keys.map { panel(it) }.toTypedArray())))

    private fun EngineBench.expressions() = panels.requests.map { it.name() }

    private fun PanelRequest.name() = targets.single().expression

    private fun key(value: String) = PanelKey(value)

    private fun Map<PanelKey, PanelState>.numberOf(key: String): Double? {
        val data = (get(key(key)) as? PanelState.Ready)?.data ?: return null
        val column =
            data.frames
                .single()
                .fields
                .single()
                .column
        return (column as Column.Numbers).values.single()
    }
}
