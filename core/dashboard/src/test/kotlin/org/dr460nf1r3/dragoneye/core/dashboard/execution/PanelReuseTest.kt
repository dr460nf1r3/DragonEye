package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.variables.queryVariable
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PanelReuseTest {
    private val job = customVariable("job", optionsOf("a", "b"))
    private val panels = rowOf(panel("uses", expression = "up{\$job}"), panel("free", expression = "down"))

    @Test
    fun `another value loads only the panels that use the variable`() =
        runTest {
            val bench = EngineBench(this)
            val dashboard = dashboard(panels, variables = listOf(job))
            bench.viewer.panels(viewOf(bench.resolve(dashboard), "uses", "free")).last()
            bench.panels.requests.clear()

            val changed = bench.resolve(dashboard, selecting("job" to chosen("b")))
            val states = bench.viewer.panels(viewOf(changed, "uses", "free")).toList()

            assertEquals(listOf("up{b}"), bench.expressions())
            assertEquals(PanelState.Loading, states.first()[PanelKey("uses")])
            assertEquals(true, states.first()[PanelKey("free")] is PanelState.Ready)
        }

    @Test
    fun `a panel waits only for the variables that it uses`() =
        runTest {
            val bench = EngineBench(this)
            val answer = CompletableDeferred<List<String>>()
            bench.source.answer = { Outcome.Success(answer.await()) }
            val dashboard = dashboard(panels, variables = listOf(queryVariable("job", query = "jobs")))
            val steps = mutableListOf<ResolvedDashboard>()
            val resolutions =
                bench.viewer.resolutions(
                    profile = SAMPLE_PROFILE,
                    dashboard = dashboard,
                    selection = VariableSelection(),
                    window = LAST_HOUR,
                )
            launch { resolutions.collect { steps += (it as Outcome.Success).value } }
            runCurrent()

            val early = bench.viewer.panels(viewOf(steps.last(), "uses", "free")).last()
            assertEquals(listOf("down"), bench.expressions())
            assertEquals(PanelState.Loading, early[PanelKey("uses")])

            answer.complete(listOf("x"))
            runCurrent()
            bench.viewer.panels(viewOf(steps.last(), "uses", "free")).last()

            assertEquals(listOf("down", "up{x}"), bench.expressions())
            assertEquals(emptySet<PanelKey>(), steps.last().waiting)
        }

    private fun EngineBench.expressions() = panels.requests.map { it.targets.single().expression }
}
