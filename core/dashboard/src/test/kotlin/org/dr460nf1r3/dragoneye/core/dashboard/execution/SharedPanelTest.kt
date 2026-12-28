package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.SHARED_PANEL_SOURCE
import org.dr460nf1r3.dragoneye.core.dashboard.model.SharedPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.periodOf
import org.dr460nf1r3.dragoneye.core.dashboard.result
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.target
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.StackError.SharedResultMissing.Reason
import org.junit.Assert.assertEquals
import org.junit.Test

/** The data source `-- Dashboard --` gives a panel the result of another one. */
class SharedPanelTest {
    private val double = Transformation(id = "double", options = JsonObject(emptyMap()))
    private val source = panel("1", expression = "up").copy(transformations = listOf(double))

    @Test
    fun `a panel shows the result of the queries of its source`() =
        runTest {
            assertShows(1.0, EngineBench(this).stateOf(copyOf("1"), source))
        }

    @Test
    fun `the transformations of the source belong to the result only if the query asks for them`() =
        runTest {
            assertShows(2.0, EngineBench(this).stateOf(copyOf("1", isTransformed = true), source))
        }

    @Test
    fun `the own transformations come after the ones of the source`() =
        runTest {
            val panel = copyOf("1", isTransformed = true).copy(transformations = listOf(double))

            assertShows(4.0, EngineBench(this).stateOf(panel, source))
        }

    @Test
    fun `own queries and the source add up to one result`() =
        runTest {
            val mixed = panel("2").copy(targets = listOf(target("own"), shared("1")))

            val state = EngineBench(this).stateOf(mixed, source)

            assertEquals(result(1.0).frames + result(1.0).frames, (state as PanelState.Ready).data.frames)
        }

    @Test
    fun `finds a source that has a source itself, and the first copy of a repeated one`() =
        runTest {
            val repeated = panel("1", expression = $$"up{job='$job'}", repeat = "job")
            val bench = EngineBench(this)

            assertShows(1.0, bench.stateOf(copyOf("3"), copyOf("1").copy(key = PanelKey("3")), repeated))
            assertEquals(
                listOf("up{job='api'}"),
                bench.panels.requests
                    .flatMap { it.targets }
                    .map { it.expression },
            )
        }

    @Test
    fun `a source that is not there and a circle are errors`() =
        runTest {
            assertEquals(failed(Reason.NO_PANEL), EngineBench(this).stateOf(copyOf("7"), source))
            assertEquals(failed(Reason.CIRCLE), EngineBench(this).stateOf(copyOf("2")))
            assertEquals(
                failed(Reason.CIRCLE),
                EngineBench(this).stateOf(copyOf("3"), copyOf("2").copy(key = PanelKey("3"))),
            )
        }

    @Test
    fun `several panels with the same source need its query one time for each round`() =
        runTest {
            val bench = EngineBench(this)
            val copies = (2..6).map { copyOf("1").copy(key = PanelKey("$it")) }
            val resolved = bench.resolve(dashboard(rowOf(source, *copies.toTypedArray())))

            bench.viewer.panels(viewOf(resolved, "1", "2", "3", "4", "5", "6")).last()

            assertEquals(1, bench.panels.requests.size)
        }

    @Test
    fun `a source that several panels need is only calculated one time for each round`() =
        runTest {
            val bench = EngineBench(this)
            val copies = (2..6).map { copyOf("1", isTransformed = true).copy(key = PanelKey("$it")) }
            val resolved = bench.resolve(dashboard(rowOf(source, *copies.toTypedArray())))

            bench.viewer.panels(viewOf(resolved, "2", "3", "4", "5", "6")).last()

            assertEquals(1, bench.transformer.calls.size)
        }

    /** Each panel shows the next one twice, so the last one would be there 2 to the power of 30 times. */
    @Test
    fun `a chain that multiplies a result is an error and needs no query`() =
        runTest {
            val bench = EngineBench(this)
            val chain =
                (2..32).map { id ->
                    val next = shared("${id + 1}", isTransformed = true)
                    panel("$id").copy(targets = listOf(next, next.copy(refId = "B")), transformations = listOf(double))
                }

            val state = bench.stateOf(*chain.toTypedArray(), panel("33"))

            assertEquals(failed(Reason.TOO_MANY), state)
            assertEquals(0, bench.panels.requests.size)
        }

    @Test
    fun `a panel with many sources is not a chain that multiplies`() =
        runTest {
            val sources = (3..52).map { panel("$it", expression = "up") }
            val all = panel("2").copy(targets = sources.map { shared(it.key.value) })

            val state = EngineBench(this).stateOf(all, *sources.toTypedArray())

            assertEquals(50, (state as PanelState.Ready).data.frames.size)
        }

    private suspend fun EngineBench.stateOf(vararg panels: Panel): PanelState {
        this.panels.answer = { Outcome.Success(result(1.0)) }
        transformer.answer = { data -> Outcome.Success(doubled(data)) }
        val variables = listOf(customVariable("job", optionsOf("api", "db")))
        val resolved = resolve(dashboard(rowOf(*panels), variables = variables))
        return viewer.panels(viewOf(resolved, "2")).last().getValue(PanelKey("2"))
    }

    private fun doubled(data: PanelData): PanelData =
        when (data) {
            result(1.0) -> result(2.0)
            result(2.0) -> result(4.0)
            else -> throw AssertionError("$data")
        }

    private fun copyOf(
        id: String,
        isTransformed: Boolean = false,
    ) = panel("2").copy(targets = listOf(shared(id, isTransformed)))

    private fun shared(
        id: String,
        isTransformed: Boolean = false,
    ): Target = target("").copy(sourceUid = SHARED_PANEL_SOURCE, shared = SharedPanel(id, isTransformed))

    private fun failed(reason: Reason) = PanelState.Failed(StackError.SharedResultMissing(reason))

    private fun assertShows(
        value: Double,
        state: PanelState,
    ) = assertEquals(result(value) to HOUR, (state as PanelState.Ready).run { data to range })

    private companion object {
        val HOUR = periodOf(start = START.minusSeconds(3600), end = START)
    }
}
