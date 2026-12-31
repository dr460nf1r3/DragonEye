package org.dr460nf1r3.dragoneye.core.dashboard.kept

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.benchWithResults
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.events.OWN
import org.dr460nf1r3.dragoneye.core.dashboard.events.annotation
import org.dr460nf1r3.dragoneye.core.dashboard.events.chart
import org.dr460nf1r3.dragoneye.core.dashboard.events.query
import org.dr460nf1r3.dragoneye.core.dashboard.failOn
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStates
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class LiveDashboardRefreshTest {
    private val rows = rowOf(panel("a"), panel("b", expression = "b \$host"), panel("c"))
    private val hosts = customVariable("host", optionsOf("one", "two"))
    private val node = dashboard(rows, variables = listOf(hosts), isStarred = true)

    @Test
    fun `saves each panel with the values of the user and the time range of the dashboard`() =
        runTest {
            val bench = benchWithResults()
            bench.catalog.dashboards += node
            bench.show(this, selecting("host" to chosen("two")), TimeWindow(from = "now-6h", to = "now"))
            bench.panels.requests.clear()
            advanceTimeBy(1.minutes)

            assertEquals(DONE, bench.refresh())
            assertEquals(listOf("a", "b two", "c"), bench.asked())
            assertEquals(node.window, bench.snapshot()?.window)
            assertEquals(setOf("a", "b", "c"), bench.savedPanels())
        }

    @Test
    fun `asks for each panel also after the clock of the phone went back`() =
        runTest {
            val bench = benchWithResults()
            bench.catalog.dashboards += node
            bench.refresh()
            bench.clock.offset = Duration.ofHours(-1)
            bench.panels.requests.clear()
            advanceTimeBy(1.minutes)

            assertEquals(DONE, bench.refresh())
            assertEquals(3, bench.asked().size)
            assertEquals(START.minusSeconds(3_540), bench.snapshot()?.takenAt)
        }

    @Test
    fun `follows a new default of the dashboard while the user has no own value`() =
        runTest {
            val bench = benchWithResults()
            bench.catalog.dashboards += node.copy(variables = listOf(hosts.copy(saved = chosen("one"))))
            bench.refresh()
            bench.catalog.dashboards[0] = node.copy(variables = listOf(hosts.copy(saved = chosen("two"))))
            bench.panels.requests.clear()

            assertEquals(DONE, bench.refresh())
            assertEquals("b two", bench.asked()[1])
        }

    /** A second refresh after one minute asks again, although an open dashboard would wait for 15 minutes. */
    @Test
    fun `a single wrong query does not stop the others and keeps its old result`() =
        runTest {
            val bench = benchWithResults()
            bench.catalog.dashboards += node
            bench.refresh()
            val old = bench.snapshot()?.panels
            advanceTimeBy(1.minutes)
            bench.failOn("a", StackError.QueryFailed("parse error"))

            assertEquals(DONE, bench.refresh())
            val new = bench.snapshot()?.panels
            assertEquals(old?.get(PanelKey("a")), new?.get(PanelKey("a")))
            assertEquals(old?.get(PanelKey("c"))?.run { readAt.plusSeconds(60) }, new?.get(PanelKey("c"))?.readAt)
        }

    @Test
    fun `a problem of the server ends the refresh and changes nothing`() =
        runTest {
            val bench = benchWithResults()
            bench.catalog.dashboards += dashboard(rowOf(*Array(9) { panel("$it") }), isStarred = true)
            bench.refresh()
            val old = bench.snapshot()
            advanceTimeBy(1.minutes)
            bench.panels.requests.clear()
            bench.failOn("2", StackError.Server(500, null))

            assertEquals(Outcome.Failure(StackError.Server(500, null)), bench.refresh())
            assertEquals(old, bench.snapshot())
            assertEquals(listOf("0", "1", "2"), bench.asked().take(3))
            assertEquals("no more load", true, bench.asked().size <= 4)
        }

    @Test
    fun `a dashboard whose queries all fail keeps what the phone has`() =
        runTest {
            val bench = benchWithResults()
            bench.catalog.dashboards += node
            bench.refresh()
            val old = bench.snapshot()
            advanceTimeBy(1.minutes)
            bench.panels.answer = { Outcome.Failure(StackError.QueryFailed("parse error")) }

            assertEquals(Outcome.Failure(StackError.QueryFailed("parse error")), bench.refresh())
            assertEquals(old, bench.snapshot())
        }

    @Test
    fun `deletes the results that the user must not see`() =
        runTest {
            val bench = benchWithResults()
            bench.catalog.dashboards += node
            bench.refresh()
            advanceTimeBy(1.minutes)
            bench.panels.answer = { Outcome.Failure(StackError.Forbidden(null)) }

            assertEquals(Outcome.Failure(StackError.Forbidden(null)), bench.refresh())
            assertEquals(emptySet<String>(), bench.savedPanels())
        }

    /** The user sees the texts and the titles, and nothing that the user can do gives such a panel a result. */
    @Test
    fun `a dashboard without a query that the app can run is complete`() =
        runTest {
            val bench = benchWithResults()
            val foreign = panel("a").run { copy(targets = targets.map { it.copy(expression = "", model = HOST) }) }
            val both = hosts.copy(choice = MULTI, saved = chosen("one", "two"))
            bench.catalog.dashboards += dashboard(rowOf(foreign), variables = listOf(both), isStarred = true)

            assertEquals(DONE, bench.refresh())
            assertEquals(emptyList<String>(), bench.asked())
            assertEquals(emptySet<String>(), bench.savedPanels())
        }

    @Test
    fun `a wrong query is an error also next to a query that the app cannot run`() =
        runTest {
            val bench = benchWithResults()
            bench.catalog.dashboards += dashboard(rowOf(panel("a"), panel("b")), isStarred = true)
            val wrong = Outcome.Failure(StackError.QueryFailed("parse error"))
            bench.failOn("a", StackError.SeveralValues("host"), others = wrong)

            assertEquals(wrong, bench.refresh())
            assertNull(bench.snapshot())
        }

    @Test
    fun `reads the annotations and the alert states of the dashboard`() =
        runTest {
            val bench = benchWithResults()
            val notes = query(OWN)
            val annotated = dashboard(rowOf(chart("1")), isStarred = true)
            bench.catalog.dashboards +=
                annotated.copy(annotations = listOf(notes, notes.copy(name = "Off", isOn = false)))
            bench.annotations.answer = { Outcome.Success(listOf(annotation("old"))) }
            bench.alerts.states = Outcome.Success(AlertStates(emptyMap(), isIncomplete = true))
            bench.refresh()

            advanceTimeBy(6.minutes)
            bench.annotations.answer = { Outcome.Success(listOf(annotation("new"))) }
            assertEquals(DONE, bench.refresh())

            assertEquals(listOf("new"), bench.savedNotes())
            assertEquals(listOf(EventNotice.AlertsIncomplete), bench.snapshot()?.eventNotices)
            assertEquals("One query is on", 2, bench.annotations.requests.size)
            assertEquals(2, bench.alerts.requests.size)
        }

    @Test
    fun `a failure of the annotations keeps the old ones and the new panels`() =
        runTest {
            val bench = benchWithResults()
            bench.catalog.dashboards +=
                dashboard(rowOf(chart("1")), isStarred = true).copy(annotations = listOf(query(OWN)))
            bench.annotations.answer = { Outcome.Success(listOf(annotation("old"))) }
            bench.refresh()

            advanceTimeBy(6.minutes)
            bench.annotations.answer = { Outcome.Failure(StackError.Unreachable) }
            assertEquals(DONE, bench.refresh())

            assertEquals(listOf("old"), bench.savedNotes())
            assertEquals(START.plusSeconds(360), bench.snapshot()?.takenAt)
        }

    @Test
    fun `asks for no annotation without a chart that shows it`() =
        runTest {
            val bench = benchWithResults()
            bench.catalog.dashboards += node.copy(annotations = listOf(query(OWN)))
            bench.refresh()

            assertEquals(0, bench.annotations.requests.size)
        }

    @Test
    fun `the dashboard on the screen keeps its results`() =
        runTest {
            val bench = benchWithResults()
            val view = viewOf(bench.resolve(node), "a")
            bench.catalog.dashboards += node.copy(uid = "other")
            bench.results.open(view)
            bench.refresh.refresh(SAMPLE_PROFILE, "other")

            assertEquals(view, bench.results.session(view)?.view)
        }

    private suspend fun EngineBench.show(
        test: TestScope,
        selection: VariableSelection,
        window: TimeWindow,
    ) {
        val view = viewOf(resolve(node, selection, window), "a").copy(window = window)
        val screen = test.launch { viewer.panels(view).last() }
        test.advanceTimeBy(10.seconds)
        screen.cancel()
        writer.flush()
    }

    private suspend fun EngineBench.refresh() = refresh.refresh(SAMPLE_PROFILE, "node").also { writer.flush() }

    private suspend fun EngineBench.savedPanels() = snapshot()?.run { panels.keys.mapTo(mutableSetOf()) { it.value } }

    private suspend fun EngineBench.savedNotes() =
        snapshot()?.run { events.values.flatten().map { (it as ChartEvent.Annotation).text } }

    private fun EngineBench.asked() = panels.requests.map { it.targets.first().expression }

    private companion object {
        val DONE = Outcome.Success(Unit)
        val HOST = JsonObject(mapOf("rawSql" to JsonPrimitive("select \$host")))
    }
}
