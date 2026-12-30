package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.benchWithResults
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.events.OWN
import org.dr460nf1r3.dragoneye.core.dashboard.events.annotation
import org.dr460nf1r3.dragoneye.core.dashboard.events.chart
import org.dr460nf1r3.dragoneye.core.dashboard.events.query
import org.dr460nf1r3.dragoneye.core.dashboard.events.requestOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStates
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration.Companion.minutes

private val OTHER_NODE =
    ResolvedVariable(customVariable("node", optionsOf("web-2")), optionsOf("web-2"), chosen("web-2"))

/** The panels and the events of a dashboard are ready at different times. */
@OptIn(ExperimentalCoroutinesApi::class)
class SnapshotEventsTest {
    @Test
    fun `keeps the events that are ready before or after the panels`() =
        runTest {
            val bench = benchWithResults()
            val resolved = bench.resolve(dashboard(rowOf(chart("1"), chart("2")), isStarred = true))
            bench.annotations.answer = { Outcome.Success(listOf(annotation("early"))) }
            bench.viewer.events(requestOf(resolved, query(OWN))).last()
            assertNull(bench.saved())

            bench.viewer.panels(viewOf(resolved, "1", "2")).last()
            assertEquals(listOf("early", "early"), bench.savedNotes())

            bench.annotations.answer = { Outcome.Success(listOf(annotation("late"))) }
            bench.viewer.events(requestOf(resolved, query(OWN)).copy(panel = PanelKey("2"))).last()
            assertEquals(listOf("early", "late"), bench.savedNotes())
        }

    @Test
    fun `keeps what the events do not show`() =
        runTest {
            val bench = benchWithResults()
            val resolved = bench.resolve(dashboard(rowOf(chart("1"), chart("2")), isStarred = true))
            val limited = query(Source.ThisDashboard(limit = 1), name = "Notes")
            val foreign = query(Source.Unsupported, name = "Tickets")
            bench.annotations.answer = { Outcome.Success(listOf(annotation("newest"))) }
            bench.viewer.panels(viewOf(resolved, "1", "2")).last()
            bench.viewer.events(requestOf(resolved, limited, foreign)).last()
            val expected = listOf(EventNotice.Limited("Notes", limit = 1), EventNotice.Unsupported("Tickets"))
            assertEquals(expected, bench.saved()?.eventNotices)

            bench.viewer.events(requestOf(resolved, limited).copy(panel = PanelKey("2"))).last()
            assertEquals("One panel does not speak for the others", expected, bench.saved()?.eventNotices)

            bench.viewer.events(requestOf(resolved, limited)).last()
            assertEquals(expected.take(1), bench.saved()?.eventNotices)
        }

    @Test
    fun `an outage after a start of the app keeps the notices of the snapshot`() =
        runTest {
            val bench = benchWithResults()
            bench.alerts.states = Outcome.Success(AlertStates(emptyMap(), isIncomplete = true))
            val resolved = bench.saveNote()
            bench.results.forget(SAMPLE_PROFILE.id, ProfileEnd.SESSION_ENDED)

            bench.loadLater(resolved)

            assertEquals(START.plusSeconds(360), bench.saved()?.takenAt)
            assertEquals(listOf(EventNotice.AlertsIncomplete), bench.saved()?.eventNotices)
        }

    @Test
    fun `an outage of the events keeps the snapshot as it is`() =
        runTest {
            val bench = benchWithResults()
            val resolved = bench.saveNote()
            val before = bench.saved()

            advanceTimeBy(6.minutes)
            bench.annotations.answer = { Outcome.Failure(StackError.Unreachable) }
            bench.viewer.events(requestOf(resolved, query(OWN))).last()
            assertEquals(before, bench.saved())

            bench.viewer.panels(viewOf(resolved, "1")).last()
            assertEquals(listOf("kept"), bench.savedNotes())
        }

    @Test
    fun `an outage of the alert states keeps the snapshot as it is`() =
        runTest {
            val bench = benchWithResults()
            val resolved = bench.saveNote()
            val before = bench.saved()

            bench.annotations.answer = { Outcome.Success(emptyList()) }
            bench.alerts.states = Outcome.Failure(StackError.Unreachable)
            bench.viewer.events(requestOf(resolved, query(OWN))).last()

            assertEquals(before, bench.saved())
        }

    @Test
    fun `an outage after a start of the app keeps the events of the snapshot`() =
        runTest {
            val bench = benchWithResults()
            bench.saveNote()
            bench.results.forget(SAMPLE_PROFILE.id, ProfileEnd.SESSION_ENDED)
            bench.annotations.answer = { Outcome.Failure(StackError.Unreachable) }
            val resolved = bench.resolve(dashboard(rowOf(chart("1")), isStarred = true))
            bench.viewer.events(requestOf(resolved, query(OWN))).last()

            bench.loadLater(resolved)

            assertEquals(START.plusSeconds(360), bench.saved()?.takenAt)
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

            bench.loadLater(resolved)

            assertEquals(listOf("kept"), bench.savedNotes())
        }

    @Test
    fun `keeps no event of other values of the variables`() =
        runTest {
            val bench = benchWithResults()
            val resolved = bench.saveNote()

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

    @Test
    fun `an answer that denies the events deletes the kept ones`() =
        runTest {
            val bench = benchWithResults()
            val resolved = bench.saveNote()

            bench.annotations.answer = { Outcome.Failure(StackError.Forbidden(null)) }
            bench.viewer.events(requestOf(resolved, query(OWN))).last()

            assertEquals(emptyList<String>(), bench.savedNotes())
        }

    @Test
    fun `the events stay in memory only until the end of the session`() =
        runTest {
            ProfileEnd.entries.forEach { end ->
                val bench = benchWithResults()
                val view = viewOf(bench.saveNote(), "1")
                bench.results.forget(ProfileId("office"), end)
                assertEquals(
                    setOf(PanelKey("1")),
                    bench.results.eventsOf(view)?.run { byPanel.keys },
                )
                bench.results.forget(SAMPLE_PROFILE.id, end)
                assertNull(bench.results.eventsOf(view))
            }
        }

    private suspend fun EngineBench.saved(): DashboardSnapshot? {
        writer.flush()
        return snapshot()
    }

    private suspend fun EngineBench.savedNotes() =
        saved()?.run { events.values.flatten().map { (it as ChartEvent.Annotation).text } }

    // The results in memory are too old by then.
    private suspend fun EngineBench.loadLater(resolved: ResolvedDashboard) {
        delay(6.minutes)
        viewer.panels(viewOf(resolved, "1")).last()
    }

    // The offline copy has one panel and the annotation "kept".
    private suspend fun EngineBench.saveNote(): ResolvedDashboard {
        val resolved = resolve(dashboard(rowOf(chart("1")), isStarred = true))
        annotations.answer = { Outcome.Success(listOf(annotation("kept"))) }
        viewer.panels(viewOf(resolved, "1")).last()
        viewer.events(requestOf(resolved, query(OWN))).last()
        writer.flush()
        return resolved
    }
}
