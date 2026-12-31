package org.dr460nf1r3.dragoneye.feature.dashboards.event

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.feature.dashboards.LAST_3_HOURS
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardViewModel
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelState
import org.dr460nf1r3.dragoneye.feature.dashboards.resolved
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.show
import org.dr460nf1r3.dragoneye.feature.dashboards.snapshot
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.Duration
import kotlin.time.Duration.Companion.seconds

private val CPU = PanelKey("cpu")
private val MEMORY = PanelKey("memory")

class EventFeedTest {
    @get:Rule
    val main = MainDispatcher()

    private val source = ANNOTATED.copy(refresh = 30.seconds)
    private val screens = ScreenEnvironment().apply { serve(source) }
    private val viewer = screens.viewer

    @Test
    fun `each chart has its events, and a scroll does not ask again`() =
        runTest {
            val viewModel = open()
            viewer.shownEvents.value = DashboardEvents(mapOf(CPU to listOf(OWN), MEMORY to listOf(FIRING)))
            settle()

            viewModel.showPanel(MEMORY, width = 200)
            settle()

            assertEquals(mapOf(CPU to listOf(OWN), MEMORY to listOf(FIRING)), viewModel.content().events)
            val request = viewer.eventRequests.single()
            assertEquals(400, request.width)
            assertEquals(LAST_3_HOURS, request.window)
            assertEquals(30.seconds, request.refresh)
            assertNull("All charts", request.panel)
        }

    @Test
    fun `only the charts that can have events have a list for them before the answer`() =
        runTest {
            val note = PanelContent.Text(PanelContent.Text.Format.MARKDOWN, "Hello")
            screens.serve(source.copy(rows = listOf(row(panel("cpu"), panel("note", content = note)))))
            val viewModel = open()

            assertEquals(mapOf(CPU to emptyList<ChartEvent>()), viewModel.content().events)

            viewModel.events.handle(EventAction.SwitchAlertStates(isOn = false))
            viewModel.events.handle(EventAction.SwitchQuery(BUILT_IN.name, isOn = false))
            viewModel.events.handle(EventAction.SwitchQuery(DEPLOYMENTS.name, isOn = false))
            settle()

            assertEquals(emptyMap<PanelKey, List<ChartEvent>>(), viewModel.content().events)
        }

    @Test
    fun `a switch changes only its query`() =
        runTest {
            val viewModel = open()
            viewModel.events.handle(EventAction.SwitchQuery(DEPLOYMENTS.name, isOn = false))
            settle()

            assertEquals(listOf(BUILT_IN, DEPLOYMENTS.copy(isOn = false)), viewer.eventRequests.last().queries)
            assertEquals(listOf(BUILT_IN, DEPLOYMENTS.copy(isOn = false)), viewModel.content().eventSettings?.queries)
            assertEquals(true, viewer.eventRequests.last().hasAlertStates)
        }

    @Test
    fun `the alert states have a switch too`() =
        runTest {
            val viewModel = open()
            viewModel.events.handle(EventAction.SwitchAlertStates(isOn = false))
            settle()

            assertEquals(false, viewer.eventRequests.last().hasAlertStates)
            assertEquals(false, viewModel.content().eventSettings?.hasAlertStates)
        }

    @Test
    fun `a hidden query runs but has no switch`() =
        runTest {
            val hidden = DEPLOYMENTS.copy(isHidden = true)
            screens.serve(source.copy(annotations = listOf(BUILT_IN, hidden)))
            val viewModel = open()

            assertEquals(listOf(BUILT_IN, hidden), viewer.eventRequests.last().queries)
            assertEquals(listOf(BUILT_IN), viewModel.content().eventSettings?.queries)
        }

    @Test
    fun `the settings say what is missing`() =
        runTest {
            val viewModel = open()
            viewer.shownEvents.value = DashboardEvents(notices = listOf(EventNotice.AlertsIncomplete))
            settle()

            assertEquals(listOf(EventNotice.AlertsIncomplete), viewModel.content().eventSettings?.notices)
        }

    @Test
    fun `a refresh of the user asks again`() =
        runTest {
            val viewModel = open()
            viewModel.refresh()
            settle()

            assertEquals(2, viewer.eventRequests.size)
        }

    @Test
    fun `a snapshot shows its own events and has no switch`() =
        runTest {
            val saved = snapshot(source).copy(events = mapOf(CPU to listOf(FOREIGN)))
            viewer.opened = Outcome.Success(OpenDashboard.Snapshot(saved))
            val viewModel = open()

            assertEquals(mapOf(CPU to listOf(FOREIGN), MEMORY to emptyList()), viewModel.content().events)
            assertNull(viewModel.content().eventSettings)
            assertEquals("There is no server to ask", 0, viewer.eventRequests.size)
        }

    @Test
    fun `a full screen starts with the events of the dashboard and asks for its panel`() =
        runTest {
            val dashboard = open()
            viewer.shownEvents.value = DashboardEvents(mapOf(CPU to listOf(OWN), MEMORY to listOf(FIRING)))
            settle()

            val panel = screens.panel("cpu")
            assertEquals(listOf(OWN), (panel.state.value as FullScreenPanelState.Content).events)
            viewer.shownEvents.value = DashboardEvents(mapOf(CPU to listOf(FOREIGN), MEMORY to listOf(FIRING)))
            show(panel.state)
            panel.measure(samples = 900, width = 300)
            settle()

            assertEquals(CPU, viewer.eventRequests.last().panel)
            assertEquals(300, viewer.eventRequests.last().width)
            assertEquals(listOf(FOREIGN), (panel.state.value as FullScreenPanelState.Content).events)
            assertEquals(setOf(CPU, MEMORY), dashboard.content().events.keys)
            assertEquals(listOf(FIRING), (screens.panel("memory").state.value as FullScreenPanelState.Content).events)
        }

    @Test
    fun `the events for other variables do not stay`() =
        runTest {
            val dashboard = open()
            viewer.shownEvents.value = DashboardEvents(mapOf(CPU to listOf(OWN)))
            settle()
            val panel = screens.panel("cpu")
            show(panel.state)
            val before = (panel.state.value as FullScreenPanelState.Content).events

            viewer.resolution = { source, _ -> Outcome.Success(resolved(source, customVariable("job", listOf("db")))) }
            dashboard.variables.choose(VariableKey("job"), VariableValue.All)
            settle()

            assertEquals(listOf(OWN), before)
            assertEquals(emptyList<ChartEvent>(), (panel.state.value as FullScreenPanelState.Content).events)
        }

    @Test
    fun `a zoom asks one time for its own period and does not repeat it`() =
        runTest {
            val panel = screens.panel("cpu")
            show(panel.state)
            panel.measure(samples = 900, width = 300)
            settle()
            val before = viewer.eventRequests.size

            listOf(2L, 1L).forEach { hours ->
                panel.zoomTo(TimeRange(start = NOW - Duration.ofHours(hours), end = NOW))
            }
            settle()

            val request = viewer.eventRequests.drop(before).single()
            assertEquals((NOW - Duration.ofHours(1)).toEpochMilli().toString(), request.window.from)
            assertNull(request.refresh)
        }

    private fun TestScope.open(): DashboardViewModel {
        val viewModel = screens.dashboard()
        show(viewModel.state)
        viewModel.events.measure(400)
        settle()
        return viewModel
    }

    private fun DashboardViewModel.content() = state.value as DashboardState.Content
}
