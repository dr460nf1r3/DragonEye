package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.feature.dashboards.LAST_3_HOURS
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.RANGE
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.assertShows
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState
import org.dr460nf1r3.dragoneye.feature.dashboards.data
import org.dr460nf1r3.dragoneye.feature.dashboards.lastDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.ShownDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.ShownPanel
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.ready
import org.dr460nf1r3.dragoneye.feature.dashboards.resolved
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.feature.dashboards.serveOnlyKept
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.show
import org.dr460nf1r3.dragoneye.feature.dashboards.snapshot
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Duration
import java.time.ZoneId
import kotlin.time.Duration.Companion.seconds

private val CPU = PanelKey("cpu")
private val LAST_HOUR = TimeRange(start = NOW - Duration.ofHours(1), end = NOW)
private val LAST_HOUR_WINDOW =
    TimeWindow(from = LAST_HOUR.start.toEpochMilli().toString(), to = NOW.toEpochMilli().toString())

class FullScreenPanelViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val cpu = panel("cpu")
    private val source = dashboard(row(cpu, panel("memory"))).copy(refresh = 30.seconds)
    private val screens = ScreenEnvironment().apply { serve(source) }
    private val viewer = screens.viewer

    @Test
    fun `starts with the panel of the dashboard before a query runs`() =
        runTest {
            val dashboard = screens.dashboard()
            show(dashboard.state)
            dashboard.showPanel(CPU, width = 300)
            settle()
            viewer.panelStates.value = mapOf(CPU to ready())
            settle()

            val first = screens.panel("cpu").state.value as FullScreenPanelState.Content

            assertEquals(cpu, first.panel)
            assertShows(expected = ready(), answer = first.result.answer)
            assertEquals(RANGE, first.viewport)
        }

    @Test
    fun `the engine does not keep a panel of a dashboard that lost its star`() =
        runTest {
            val dashboard = screens.dashboard()
            show(dashboard.state)
            assertTrue(source.isStarred)
            dashboard.setStarred(false)
            settle()

            open()

            assertFalse(viewer.lastDashboard.dashboard.isStarred)
        }

    @Test
    fun `a panel that waits for its variables loads, and is only missing at the end`() =
        runTest {
            val rest = Channel<Unit>()
            val empty = resolved(source).copy(rows = emptyList())
            viewer.steps =
                flow {
                    emit(empty)
                    rest.receive()
                }
            viewer.resolution = { _, _ -> Outcome.Success(empty) }
            val viewModel = screens.panel("cpu")
            show(viewModel.state)
            assertEquals(FullScreenPanelState.Loading, viewModel.state.value)

            rest.send(Unit)
            settle()

            assertEquals(FullScreenPanelState.Failed(StackError.NotFound), viewModel.state.value)
        }

    @Test
    fun `a zoom shows the old result at once and then queries once for its end`() =
        runTest {
            val viewModel = open()
            val views = viewer.views.size

            listOf(2L, 1L).forEach { hours ->
                viewModel.zoomTo(TimeRange(start = NOW - Duration.ofHours(hours), end = NOW))
            }
            testScheduler.runCurrent()
            assertEquals(LAST_HOUR, viewModel.content().viewport)
            assertShows(expected = ready(), answer = viewModel.content().result.answer)
            settle()

            assertEquals(views + 1, viewer.views.size)
            assertEquals(LAST_HOUR_WINDOW, viewer.views.last().window)
            assertNull("A fixed time never has new data", viewer.views.last().refresh)
            assertShows(expected = ready(), answer = viewModel.content().result.answer)
        }

    @Test
    fun `without a session the chart is gone, because the next user can be another one`() =
        runTest {
            val viewModel = open()
            assertShows(expected = ready(), answer = viewModel.content().result.answer)

            viewer.panelStates.value = mapOf(CPU to PanelState.Failed(StackError.SignedOut))
            settle()

            assertEquals(PanelResult(error = StackError.SignedOut), viewModel.content().result)
        }

    @Test
    fun `reset shows the time of the dashboard again`() =
        runTest {
            val viewModel = open()
            viewModel.zoomTo(LAST_HOUR)
            settle()

            viewModel.resetZoom()
            settle()

            assertFalse(viewModel.content().isZoomed)
            assertEquals(LAST_3_HOURS, viewer.views.last().window)
        }

    @Test
    fun `the dashboard takes the time of the chart`() =
        runTest {
            val dashboard = screens.dashboard()
            show(dashboard.state)
            val viewModel = open()
            viewModel.zoomTo(LAST_HOUR)
            settle()

            viewModel.applyRange()
            settle()

            assertEquals(LAST_HOUR_WINDOW, (dashboard.state.value as DashboardState.Content).window)
            assertFalse(viewModel.content().isZoomed)
        }

    @Test
    fun `a panel with a time shift is not shifted twice`() =
        runTest {
            screens.serve(dashboard(row(cpu.copy(query = cpu.query.copy(timeShift = "1d")))))
            val viewModel = open()
            viewModel.zoomTo(LAST_HOUR)
            settle()

            val queried =
                viewer.lastDashboard
                    .rows
                    .single()
                    .panels
                    .single()
            assertNull(queried.query.timeShift)
            assertFalse(viewModel.content().isRangeApplicable)
        }

    @Test
    fun `the zoom and the time of the dashboard survive the end of the process`() =
        runTest {
            val dashboard = screens.dashboard()
            show(dashboard.state)
            dashboard.show(TimeWindow(from = "now-1d", to = "now"))
            val saved = SavedStateHandle()
            open(saved).zoomTo(LAST_HOUR)
            settle()
            screens.endProcess()

            val restored = open(saved)
            assertEquals(LAST_HOUR, restored.content().viewport)
            restored.resetZoom()
            settle()
            assertEquals(TimeWindow(from = "now-1d", to = "now"), viewer.views.last().window)
        }

    @Test
    fun `a snapshot can be zoomed but has no query`() =
        runTest {
            viewer.serveOnlyKept(snapshot(source, panels = mapOf(CPU to data())))
            val viewModel = open()
            viewModel.zoomTo(LAST_HOUR)
            settle()

            val result = viewModel.content().result
            assertEquals(data(), result.answer?.data)
            assertTrue(viewer.views.isEmpty())
            assertFalse(viewModel.content().isRangeApplicable)
        }

    @Test
    fun `the app gets the period of the zoom`() =
        runTest {
            val viewModel = open()
            val dashboard =
                ShownDashboard(uid = UID, title = source.title, window = LAST_3_HOURS, values = emptyMap())
            assertEquals(ShownPanel(dashboard, CPU, title = "cpu"), viewModel.state.value.shown())

            viewModel.zoomTo(LAST_HOUR)
            settle()

            val zoomed = dashboard.copy(window = LAST_HOUR_WINDOW)
            assertEquals(ShownPanel(zoomed, CPU, title = "cpu"), viewModel.state.value.shown())
        }

    @Test
    fun `the panel keeps its own time zone`() =
        runTest {
            screens.device.zone = ZoneId.of("Asia/Tokyo")
            screens.serve(dashboard(row(cpu.copy(timeZone = DashboardZone.Device))))

            assertEquals(ZoneId.of("Asia/Tokyo"), open().content().zone)
        }

    @Test
    fun `a panel that is no longer in the dashboard is an error`() =
        runTest {
            val viewModel = screens.panel("gone")
            show(viewModel.state)

            assertEquals(FullScreenPanelState.Failed(StackError.NotFound), viewModel.state.value)
        }

    private fun TestScope.open(saved: SavedStateHandle = SavedStateHandle()): FullScreenPanelViewModel {
        viewer.panelStates.value = mapOf<PanelKey, PanelState>(CPU to ready())
        val viewModel = screens.panel("cpu", saved)
        show(viewModel.state)
        viewModel.measure(samples = 1000, width = 300)
        settle()
        return viewModel
    }

    private fun FullScreenPanelViewModel.content() = state.value as FullScreenPanelState.Content
}
