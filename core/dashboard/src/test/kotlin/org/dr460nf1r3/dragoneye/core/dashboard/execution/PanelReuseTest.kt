package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.SharedPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.dashboard.target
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
            val states = bench.statesAfterChange(dashboard, "uses", "free")

            assertEquals(listOf("up{b}"), bench.expressions())
            assertEquals(PanelState.Loading, states.first()[PanelKey("uses")])
            assertEquals(true, states.first()[PanelKey("free")] is PanelState.Ready)
        }

    /** The variable is not in the panel itself, but in the queries and the steps of the panel whose result it shows. */
    @Test
    fun `another value loads a panel again whose shared result or transformation uses the variable`() =
        runTest {
            val bench = EngineBench(this)
            val shared = target("").copy(shared = SharedPanel(id = "uses", hasTransformations = true))
            val step = Transformation(id = "organize", options = JsonObject(mapOf("name" to JsonPrimitive("\$job"))))
            val row =
                rowOf(
                    panels.panels.first(),
                    panel("shows").copy(targets = listOf(shared)),
                    panel("changes", expression = "down").copy(transformations = listOf(step)),
                )
            val dashboard = dashboard(row, variables = listOf(job))
            val states = bench.statesAfterChange(dashboard, "shows", "changes")

            assertEquals(setOf(PanelState.Loading), states.first().values.toSet())
            assertEquals(setOf("up{b}", "down"), bench.expressions().toSet())
            val options =
                bench.transformer.calls
                    .last()
                    .first
                    .single()
                    .options
            assertEquals(JsonPrimitive("b"), options["name"])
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

    @Test
    fun `an answer is right in another view only for a panel that asks the same`() =
        runTest {
            val bench = EngineBench(this)
            val dashboard = dashboard(panels, variables = listOf(job))
            val before = viewOf(bench.resolve(dashboard))
            val changed = viewOf(bench.resolve(dashboard, selecting("job" to chosen("b"))))
            val later = before.copy(window = TimeWindow(from = "now-2h", to = "now"))

            assertEquals(setOf(PanelKey("free")), bench.viewer.samePanels(changed, earlier = before))
            assertEquals(emptySet<PanelKey>(), bench.viewer.samePanels(later, earlier = before))
        }

    @Test
    fun `an earlier answer is due only while the app asks for a new one`() =
        runTest {
            val bench = EngineBench(this)
            val resolved = bench.resolve(dashboard(panels, variables = listOf(job)))
            bench.viewer.panels(viewOf(resolved, "free")).last()

            val scrolled = bench.viewer.panels(viewOf(resolved, "free", "uses")).toList()
            assertEquals(listOf(false, false), scrolled.dueOf("free"))

            val repeated = bench.viewer.panels(viewOf(resolved, "free", "uses")).toList()
            assertEquals(listOf(true, false), listOf(repeated.first(), repeated.last()).dueOf("free"))
            val session = bench.results.open(viewOf(resolved, "free"))
            assertEquals(listOf(false, false), session.results.values.map { it.state.isDue })
        }

    private fun List<Map<PanelKey, PanelState>>.dueOf(panel: String) =
        map { (it.getValue(PanelKey(panel)) as PanelState.Ready).isDue }

    // Only the requests after the change stay in the bench.
    private suspend fun EngineBench.statesAfterChange(
        dashboard: Dashboard,
        vararg ids: String,
    ): List<Map<PanelKey, PanelState>> {
        viewer.panels(viewOf(resolve(dashboard), *ids)).last()
        panels.requests.clear()
        val changed = resolve(dashboard, selecting("job" to chosen("b")))
        return viewer.panels(viewOf(changed, *ids)).toList()
    }

    private fun EngineBench.expressions() = panels.requests.map { it.targets.single().expression }
}
