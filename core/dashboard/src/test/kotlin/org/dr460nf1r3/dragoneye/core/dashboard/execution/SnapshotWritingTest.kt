package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.events.OWN
import org.dr460nf1r3.dragoneye.core.dashboard.events.annotation
import org.dr460nf1r3.dragoneye.core.dashboard.events.chart
import org.dr460nf1r3.dragoneye.core.dashboard.events.query
import org.dr460nf1r3.dragoneye.core.dashboard.events.requestOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.periodOf
import org.dr460nf1r3.dragoneye.core.dashboard.result
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.variables.queryVariable
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSnapshotStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

private const val FEED = "https://feed.example.org/news.xml"

private val OTHER_NODE =
    ResolvedVariable(customVariable("node", optionsOf("web-2")), optionsOf("web-2"), chosen("web-2"))

@OptIn(ExperimentalCoroutinesApi::class)
class SnapshotWritingTest {
    @Test
    fun `keeps the result of a starred dashboard`() =
        runTest {
            val bench = benchWithResults()
            val resolved = bench.resolvedWith("a")

            bench.viewer.panels(viewOf(resolved, "a")).last()

            val range = periodOf(start = START.minusSeconds(3_600), end = START)
            val expected =
                DashboardSnapshot(
                    takenAt = START,
                    resolved = resolved,
                    range = range,
                    panels = mapOf(PanelKey("a") to result(1.0)),
                )
            assertEquals(expected, bench.snapshot())
        }

    /** Without the names, the saved data would look like the result of the panel. */
    @Test
    fun `names the transformations that the saved data does not have`() =
        runTest {
            val bench = benchWithResults()
            bench.transformer.answer = { Outcome.Success(it.copy(unsupportedTransformations = listOf("spatial"))) }
            val changed =
                panel("a")
                    .copy(transformations = listOf(Transformation(id = "spatial", options = JsonObject(emptyMap()))))
            val resolved = bench.resolve(dashboard(rowOf(changed), isStarred = true))

            bench.viewer.panels(viewOf(resolved, "a")).last()

            val expected = result(1.0).copy(unsupportedTransformations = listOf("spatial"))
            assertEquals(mapOf(PanelKey("a") to expected), bench.snapshot()?.panels)
        }

    @Test
    fun `keeps nothing of a dashboard without a star`() =
        runTest {
            val bench = benchWithResults()

            bench.viewer.panels(viewOf(bench.resolvedWith("a", isStarred = false), "a")).last()

            assertNull(bench.snapshot())
        }

    /** The values are in the titles and in the variables, and not only in the answers. */
    @Test
    fun `keeps nothing of a dashboard whose variable has values from log lines`() =
        runTest {
            val bench = benchWithResults()
            val field = queryVariable("user", query = "").copy(queryFields = mapOf("type" to "2", "label" to "user"))
            val dashboard = dashboard(rowOf(panel("a")), variables = listOf(field), isStarred = true)

            bench.viewer.panels(viewOf(bench.resolve(dashboard), "a")).last()

            assertNull(bench.snapshot())
        }

    @Test
    fun `a failed refresh does not replace the snapshot`() =
        runTest {
            val bench = benchWithResults()
            val view = viewOf(bench.resolvedWith("a"), "a")
            bench.viewer.panels(view).last()
            val before = bench.snapshot()

            advanceTimeBy(1.minutes)
            bench.panels.answer = { Outcome.Failure(StackError.Unreachable) }
            bench.viewer.panels(view).last()

            assertEquals(before, bench.snapshot())
        }

    @Test
    fun `collects the panels that the user scrolls to`() =
        runTest {
            val snapshot = benchWithResults().snapshotAfterScroll(pause = 1.minutes)

            assertEquals(setOf(PanelKey("a"), PanelKey("b")), snapshot?.run { panels.keys })
            assertEquals(START.plusSeconds(60), snapshot?.takenAt)
        }

    @Test
    fun `does not give an old result the age of a new one`() =
        runTest {
            assertEquals(
                setOf(PanelKey("b")),
                benchWithResults().snapshotAfterScroll(pause = 6.minutes)?.run { panels.keys },
            )
        }

    @Test
    fun `keeps the rows of a dashboard list, and no alerts and no news`() =
        runTest {
            val bench = EngineBench(this)
            bench.alertLists.answer = Outcome.Success(AlertItems(sections = emptyList(), count = 3))
            val contents =
                mapOf("alerts" to AlertListContent(), "news" to NewsContent(FEED), "list" to DashboardListContent())
            val lists = contents.map { (key, content) -> panel(key).copy(content = content) }.toTypedArray()
            val resolved = bench.resolve(dashboard(rowOf(*lists), isStarred = true))

            val shown = bench.viewer.panels(viewOf(resolved, *contents.keys.toTypedArray())).last()

            assertEquals(3, shown.values.count { (it as PanelState.Ready).data.items != null })
            val kept = checkNotNull(bench.snapshot()).panels
            assertEquals(setOf(PanelKey("list")), kept.keys)
            assertTrue(kept.getValue(PanelKey("list")).items is DashboardItems)
        }

    @Test
    fun `keeps the events that are ready before or after the panels`() =
        runTest {
            val bench = benchWithResults()
            val resolved = bench.resolve(dashboard(rowOf(chart("1"), chart("2")), isStarred = true))
            bench.annotations.answer = { Outcome.Success(listOf(annotation("early"))) }
            bench.viewer.events(requestOf(resolved, query(OWN))).last()
            assertNull(bench.snapshot())

            bench.viewer.panels(viewOf(resolved, "1", "2")).last()
            assertEquals(listOf("early", "early"), bench.savedNotes())

            bench.annotations.answer = { Outcome.Success(listOf(annotation("late"))) }
            bench.viewer.events(requestOf(resolved, query(OWN)).copy(panel = PanelKey("2"))).last()
            assertEquals(listOf("early", "late"), bench.savedNotes())
        }

    @Test
    fun `an outage of the events keeps the snapshot as it is`() =
        runTest {
            val bench = benchWithResults()
            val resolved = bench.saveNote()
            val before = bench.snapshot()

            advanceTimeBy(6.minutes)
            bench.annotations.answer = { Outcome.Failure(StackError.Unreachable) }
            bench.viewer.events(requestOf(resolved, query(OWN))).last()
            assertEquals(before, bench.snapshot())

            bench.viewer.panels(viewOf(resolved, "1")).last()
            assertEquals(listOf("kept"), bench.savedNotes())
        }

    @Test
    fun `an outage of the alert states keeps the snapshot as it is`() =
        runTest {
            val bench = benchWithResults()
            val resolved = bench.saveNote()
            val before = bench.snapshot()

            bench.annotations.answer = { Outcome.Success(emptyList()) }
            bench.alerts.states = Outcome.Failure(StackError.Unreachable)
            bench.viewer.events(requestOf(resolved, query(OWN))).last()

            assertEquals(before, bench.snapshot())
        }

    @Test
    fun `an outage after a start of the app keeps the events of the snapshot`() =
        runTest {
            val before = benchWithResults()
            before.saveNote()
            val bench = benchWithResults(before.snapshots)
            bench.annotations.answer = { Outcome.Failure(StackError.Unreachable) }
            val resolved = bench.resolve(dashboard(rowOf(chart("1")), isStarred = true))
            bench.viewer.events(requestOf(resolved, query(OWN))).last()

            advanceTimeBy(6.minutes)
            bench.viewer.panels(viewOf(resolved, "1")).last()

            assertEquals(START.plusSeconds(360), bench.snapshot()?.takenAt)
            assertEquals(listOf("kept"), bench.savedNotes())
        }

    @Test
    fun `a zoom of one chart does not remove the events of the dashboard`() =
        runTest {
            val bench = benchWithResults()
            val resolved = bench.saveNote()
            bench.annotations.answer = { Outcome.Success(emptyList()) }
            val zoomed = requestOf(resolved, query(OWN)).copy(window = TimeWindow(from = "now-5m", to = "now"))
            bench.viewer.events(zoomed).last()

            advanceTimeBy(6.minutes)
            bench.viewer.panels(viewOf(resolved, "1")).last()

            assertEquals(listOf("kept"), bench.savedNotes())
        }

    @Test
    fun `keeps no event of other values of the variables`() =
        runTest {
            val bench = benchWithResults()
            val resolved = bench.saveNote(chart("1", expression = "up{node=\"\$node\"}"))

            bench.viewer.panels(viewOf(resolved.copy(variables = listOf(OTHER_NODE)), "1")).last()

            assertEquals(emptyList<String>(), bench.savedNotes())
        }

    @Test
    fun `keeps no event of another time window`() =
        runTest {
            val bench = benchWithResults()
            val resolved = bench.resolve(dashboard(rowOf(chart("1")), isStarred = true))
            bench.annotations.answer = { Outcome.Success(listOf(annotation("zoomed"))) }
            bench.viewer.panels(viewOf(resolved, "1")).last()

            val zoomed = requestOf(resolved, query(OWN)).copy(window = TimeWindow(from = "now-5m", to = "now"))
            bench.viewer.events(zoomed).last()

            assertEquals(emptyList<String>(), bench.savedNotes())
        }

    private suspend fun EngineBench.savedNotes() =
        snapshot()?.run { events.values.flatten().map { (it as ChartEvent.Annotation).text } }

    private suspend fun EngineBench.snapshotAfterScroll(pause: Duration): DashboardSnapshot? {
        val resolved = resolvedWith("a", "b")
        viewer.panels(viewOf(resolved, "a")).last()
        delay(pause)
        viewer.panels(viewOf(resolved, "b")).last()
        return snapshot()
    }

    // The offline copy has one panel and the annotation "kept".
    private suspend fun EngineBench.saveNote(panel: Panel = chart("1")): ResolvedDashboard {
        val resolved = resolve(dashboard(rowOf(panel), isStarred = true))
        annotations.answer = { Outcome.Success(listOf(annotation("kept"))) }
        viewer.panels(viewOf(resolved, "1")).last()
        viewer.events(requestOf(resolved, query(OWN))).last()
        return resolved
    }

    private fun TestScope.benchWithResults(snapshots: FakeSnapshotStore = FakeSnapshotStore()) =
        EngineBench(this, snapshots).apply { panels.answer = { _: PanelRequest -> Outcome.Success(result(1.0)) } }

    private suspend fun EngineBench.snapshot() = snapshots.read(SAMPLE_PROFILE.id, "node")

    private suspend fun EngineBench.resolvedWith(
        vararg keys: String,
        isStarred: Boolean = true,
    ): ResolvedDashboard = resolve(dashboard(rowOf(*keys.map { panel(it) }.toTypedArray()), isStarred = isStarred))
}
