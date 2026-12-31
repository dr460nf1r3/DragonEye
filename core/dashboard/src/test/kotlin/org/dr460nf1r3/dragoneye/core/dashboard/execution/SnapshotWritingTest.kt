package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.benchWithResults
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.failOn
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.RecentDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.resolvedWith
import org.dr460nf1r3.dragoneye.core.dashboard.result
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.snapshotOf
import org.dr460nf1r3.dragoneye.core.dashboard.variables.queryVariable
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val TEXT = PanelContent.Text(PanelContent.Text.Format.MARKDOWN, "# Title")
private const val FEED = "https://feed.example.org/news.xml"

@OptIn(ExperimentalCoroutinesApi::class)
class SnapshotWritingTest {
    @Test
    fun `keeps the result of a starred dashboard`() =
        runTest {
            val bench = benchWithResults()
            val resolved = bench.resolvedWith("a", isStarred = true)

            bench.viewer.panels(viewOf(resolved, "a")).last()
            runCurrent()

            assertEquals(snapshotOf(resolved), bench.snapshot())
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
            bench.writer.flush()

            val expected = result(1.0).copy(unsupportedTransformations = listOf("spatial"))
            assertEquals(mapOf(PanelKey("a") to expected), bench.snapshot()?.run { panels.mapValues { it.value.data } })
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
    fun `deletes the result of a dashboard whose variable has values from log lines`() =
        runTest {
            val bench = benchWithResults()
            val field = queryVariable("user", query = "").copy(queryFields = mapOf("type" to "2", "label" to "user"))
            bench.show(viewOf(bench.resolvedWith("a", isStarred = true), "a"))
            val before = bench.snapshot()
            val dashboard = dashboard(rowOf(panel("a")), variables = listOf(field), isStarred = true)
            bench.show(viewOf(bench.resolve(dashboard), "a"))

            assertEquals(true to null, (before != null) to bench.snapshot())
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

    @Test
    fun `keeps the rows of dashboards and of annotations, and no alerts and no news`() =
        runTest {
            val bench = EngineBench(this)
            bench.alertLists.answer = Outcome.Success(AlertItems(sections = emptyList(), count = 3))
            val contents =
                mapOf(
                    "alerts" to AlertListContent(),
                    "news" to NewsContent(FEED),
                    "list" to DashboardListContent(),
                    "notes" to AnnotationListContent(),
                )
            val lists = contents.map { (key, content) -> panel(key).copy(content = content) }.toTypedArray()
            val resolved = bench.resolve(dashboard(rowOf(*lists), isStarred = true))

            val shown = bench.viewer.panels(viewOf(resolved, *contents.keys.toTypedArray())).last()

            assertEquals(4, shown.values.count { (it as PanelState.Ready).data.items != null })
            bench.writer.flush()
            val kept = checkNotNull(bench.snapshot()).panels
            assertEquals(setOf(PanelKey("list"), PanelKey("notes")), kept.keys)
            assertTrue(kept.getValue(PanelKey("list")).data.items is DashboardItems)
            assertTrue(kept.getValue(PanelKey("notes")).data.items is AnnotationItems)
        }

    /** The user can clear the recent dashboards, and a copy of them would stay. */
    @Test
    fun `keeps no recent dashboards`() =
        runTest {
            val bench = EngineBench(this)
            bench.catalog.summaries +=
                DashboardSummary(uid = "node", title = "Node", folder = null, tags = emptyList(), isStarred = false)
            bench.recent.add(SAMPLE_PROFILE, RecentDashboard("node", START))
            val list = panel("list").copy(content = DashboardListContent(hasStarred = false, hasRecent = true))
            val resolved = bench.resolve(dashboard(rowOf(list), isStarred = true))

            val shown = bench.viewer.panels(viewOf(resolved, "list")).last()
            bench.writer.flush()

            val state = shown.getValue(PanelKey("list")) as PanelState.Ready
            val kept = checkNotNull(bench.snapshot()).panels.getValue(PanelKey("list"))
            assertEquals(listOf("node"), recentIn(state.data))
            assertEquals(null, recentIn(kept.data))
        }

    private fun recentIn(data: PanelData): List<String>? {
        val items = checkNotNull(data.items) as DashboardItems
        val recent = items.sections.single()
        return recent.dashboards?.map { it.uid }
    }

    /** A panel without a query is always ready, and that says nothing about the others. */
    @Test
    fun `a failed round for another time does not replace the kept panels`() =
        runTest {
            val bench = benchWithResults()
            val row = rowOf(panel("text").copy(content = TEXT), panel("a"))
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
