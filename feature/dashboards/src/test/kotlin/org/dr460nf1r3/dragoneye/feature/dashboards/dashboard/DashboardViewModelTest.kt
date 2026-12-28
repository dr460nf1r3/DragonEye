package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.SIGNED_IN
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.assertShows
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.data
import org.dr460nf1r3.dragoneye.feature.dashboards.lastDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.open.SnapshotAge
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.ready
import org.dr460nf1r3.dragoneye.feature.dashboards.resolved
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.show
import org.dr460nf1r3.dragoneye.feature.dashboards.snapshot
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.fakes.option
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
private val MEMORY = PanelKey("memory")
private val YESTERDAY = TimeWindow(from = "now-1d/d", to = "now-1d/d")

class DashboardViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val source = dashboard(row(panel("cpu")), row(panel("memory"), title = "Memory", isCollapsed = true))
    private val screens = ScreenEnvironment().apply { serve(source) }
    private val viewer = screens.viewer

    @Test
    fun `queries only the visible panels`() =
        runTest {
            val viewModel = open()

            assertEquals(mapOf(CPU to 300), viewer.views.last().widths)
            viewModel.showPanel(CPU, width = null)
            viewModel.showPanel(MEMORY, width = 200)
            settle()

            assertEquals(mapOf(MEMORY to 200), viewer.views.last().widths)
        }

    @Test
    fun `a panel that left the screen keeps its result`() =
        runTest {
            val viewModel = open()
            viewer.panelStates.value = mapOf(CPU to ready())
            viewModel.showPanel(CPU, width = null)
            settle()
            viewer.panelStates.value = emptyMap()
            settle()

            assertShows(expected = ready(), answer = viewModel.content().results[CPU]?.answer)
        }

    @Test
    fun `a failed refresh keeps the last good result and has a mark`() =
        runTest {
            val viewModel = openWithData()
            viewer.panelStates.value = mapOf(CPU to PanelState.Failed(StackError.Server(500, null)))
            settle()

            val result = viewModel.content().results.getValue(CPU)
            assertShows(expected = ready(), answer = result.answer)
            assertEquals(StackError.Server(500, null), result.error)
            assertNull(viewModel.content().problem)
        }

    @Test
    fun `an error of the whole stack is a problem of the screen`() =
        runTest {
            val viewModel = open()
            viewer.panelStates.value = mapOf(CPU to PanelState.Failed(StackError.SignedOut))
            settle()

            assertEquals(StackError.SignedOut, viewModel.content().problem)
        }

    @Test
    fun `another time never shows the results of the time before`() =
        runTest {
            val viewModel = openWithData()

            viewer.panelStates.value = mapOf(CPU to PanelState.Loading)
            viewModel.show(YESTERDAY)
            settle()

            assertEquals(YESTERDAY, viewer.views.last().window)
            assertEquals(YESTERDAY, viewModel.content().window)
            assertNull(
                viewModel
                    .content()
                    .results
                    .getValue(CPU)
                    .answer,
            )
        }

    @Test
    fun `no state on the way to another time has the results of the time before`() =
        runTest {
            val viewModel = openWithData()
            val seen = mutableListOf<DashboardState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.toList(seen) }

            viewModel.show(YESTERDAY)
            settle()

            val later = seen.filterIsInstance<DashboardState.Content>().filter { it.window == YESTERDAY }
            assertEquals(emptyMap<PanelKey, PanelResult>(), later.first().results)
        }

    @Test
    fun `each panel has its own time zone or the one of the dashboard`() =
        runTest {
            val kathmandu = panel("kathmandu").copy(timeZone = DashboardZone.Fixed("Asia/Kathmandu"))
            val phone = panel("phone").copy(timeZone = DashboardZone.Device)
            screens.device.zone = ZoneId.of("Asia/Tokyo")
            screens.serve(dashboard(row(panel("cpu"), kathmandu, phone)))

            val viewModel = screens.dashboard()
            show(viewModel.state)
            val content = viewModel.content()

            assertEquals(
                listOf("UTC", "Asia/Kathmandu", "Asia/Tokyo").map(ZoneId::of),
                listOf(CPU, kathmandu.key, phone.key).map(content::zoneOf),
            )
        }

    @Test
    fun `the times follow the zone of the phone`() =
        runTest {
            screens.serve(dashboard(row(panel("cpu"))).copy(timeZone = DashboardZone.Device))
            val viewModel = screens.dashboard()
            show(viewModel.state)
            viewModel.showPanel(CPU, width = 300)
            settle()
            screens.device.zone = ZoneId.of("Asia/Tokyo")
            viewer.panelStates.value = mapOf(CPU to ready())
            settle()

            assertEquals(ZoneId.of("Asia/Tokyo"), viewModel.content().zoneOf(CPU))
        }

    @Test
    fun `a variable that is hidden in Grafana is not a choice`() =
        runTest {
            val visible = customVariable("job", listOf("node"))
            val hidden = customVariable("secret", listOf("x"))
            val custom = hidden.variable as Variable.Custom
            viewer.resolution = { dashboard, _ ->
                Outcome.Success(resolved(dashboard, visible, hidden.copy(variable = custom.copy(isHidden = true))))
            }

            assertEquals(listOf(visible), open().content().variables)
        }

    @Test
    fun `another value resolves the variables again and keeps the other values`() =
        runTest {
            viewer.resolution = { dashboard, selection ->
                val job = selection.values["job"] ?: VariableValue.Chosen(listOf(option("node")))
                val names = (job as VariableValue.Chosen).options.map { "${it.value}-1" }
                Outcome.Success(resolved(dashboard, customVariable("instance", names)))
            }
            val viewModel = open()
            viewModel.variables.choose(VariableKey("instance"), VariableValue.All)
            viewModel.variables.choose(VariableKey("job"), VariableValue.Chosen(listOf(option("mysql"))))
            settle()

            assertEquals(
                listOf(option("mysql-1")),
                viewModel
                    .content()
                    .variables
                    .single()
                    .options,
            )
            assertEquals(
                viewModel.content().variables,
                viewer.lastDashboard.variables,
            )
        }

    @Test
    fun `variables that do not load keep the dashboard and show the problem`() =
        runTest {
            val viewModel = open()
            viewer.resolution = { _, _ -> Outcome.Failure(StackError.Unreachable) }
            viewModel.show(YESTERDAY)
            settle()

            assertEquals(source.window, viewModel.content().window)
            assertEquals(StackError.Unreachable, viewModel.content().problem)
        }

    @Test
    fun `a refresh ends when each visible panel has an answer`() =
        runTest {
            val viewModel = openWithData()
            val views = viewer.views.size

            viewModel.refresh()
            settle()
            assertEquals(views + 1, viewer.views.size)
            assertEquals(viewer.views[views - 1], viewer.views.last())
            assertTrue(viewModel.content().isRefreshing)

            viewer.panelStates.value = mapOf(CPU to ready(middle = 80.0))
            settle()
            assertFalse(viewModel.content().isRefreshing)
        }

    @Test
    fun `the refresh interval of the user replaces the one of the dashboard`() =
        runTest {
            screens.serve(source.copy(refresh = 30.seconds))
            val viewModel = open()
            assertEquals(30.seconds, viewer.views.last().refresh)

            viewModel.refreshEvery(5.seconds)
            settle()
            assertEquals(5.seconds, viewer.views.last().refresh)

            viewModel.refreshEvery(null)
            settle()
            assertNull(viewer.views.last().refresh)
        }

    @Test
    fun `the choices survive the end of the process`() =
        runTest {
            val saved = SavedStateHandle()
            val before = open(saved)
            before.show(YESTERDAY)
            before.refreshEvery(5.seconds)
            before.variables.choose(VariableKey("job"), VariableValue.All)
            before.toggleRow(
                before
                    .content()
                    .rows
                    .last()
                    .key,
            )
            settle()
            screens.endProcess()

            var selected: Any? = null
            viewer.resolution = { dashboard, selection ->
                selected = selection.values["job"]
                Outcome.Success(resolved(dashboard))
            }
            val content = open(saved).content()

            assertEquals(YESTERDAY, content.window)
            assertEquals(5.seconds, content.refresh)
            assertEquals(VariableValue.All, selected)
            assertFalse(content.rows.last().isCollapsed)
        }

    @Test
    fun `a dashboard without a connection shows the snapshot and its age`() =
        runTest {
            val takenAt = NOW - Duration.ofMinutes(20)
            val snapshot = snapshot(source, panels = mapOf(CPU to data()), takenAt = takenAt)
            viewer.opened = Outcome.Success(OpenDashboard.Snapshot(snapshot))
            val viewModel = open()

            val content = viewModel.content()
            assertEquals(SnapshotAge(takenAt = takenAt, now = NOW), content.snapshot)
            assertEquals(
                data(),
                content.results
                    .getValue(CPU)
                    .answer
                    ?.data,
            )
            assertTrue("A snapshot has no queries", viewer.views.isEmpty())

            screens.serve(source)
            viewModel.refresh()
            settle()
            assertNull(viewModel.content().snapshot)
        }

    @Test
    fun `a new login loads the dashboard`() =
        runTest {
            screens.sessions.setState(SAMPLE_PROFILE.id, SessionState.SignedOut)
            viewer.opened = Outcome.Failure(StackError.SignedOut)
            val viewModel = open()
            assertEquals(DashboardState.Failed(StackError.SignedOut), viewModel.state.value)

            screens.serve(source)
            screens.sessions.setState(SAMPLE_PROFILE.id, SIGNED_IN)
            settle()

            assertEquals(source.title, viewModel.content().title)
        }

    @Test
    fun `a star reaches the engine and goes back when the server refuses it`() =
        runTest {
            screens.serve(source.copy(isStarred = false))
            val viewModel = open()
            viewModel.setStarred(true)
            settle()
            assertTrue(viewModel.content().isStarred)
            assertTrue(
                "The engine only keeps starred dashboards",
                viewer.lastDashboard.dashboard.isStarred,
            )

            screens.catalog.error = StackError.Forbidden(null)
            viewModel.setStarred(false)
            settle()
            assertTrue(viewModel.content().isStarred)
            assertEquals(StackError.Forbidden(null), viewModel.content().problem)
        }

    @Test
    fun `a screen that comes back shows the last results at once`() =
        runTest {
            val viewModel = screens.dashboard()
            val visible = MutableStateFlow(true)
            show(viewModel.state, visible)
            viewModel.showPanel(CPU, width = 300)
            settle()
            viewer.panelStates.value = mapOf(CPU to ready())
            settle()
            visible.value = false
            advanceTimeBy(60.seconds)

            viewer.opened = Outcome.Failure(StackError.Unreachable)
            viewer.panelStates.value = mapOf(CPU to PanelState.Loading)
            visible.value = true
            settle()

            val result = viewModel.content().results.getValue(CPU)
            assertShows(expected = ready(), answer = result.answer)
            assertTrue(result.isLoading)
        }

    private fun TestScope.openWithData(): DashboardViewModel {
        val viewModel = open()
        viewer.panelStates.value = mapOf(CPU to ready())
        settle()
        return viewModel
    }

    private fun TestScope.open(saved: SavedStateHandle = SavedStateHandle()): DashboardViewModel {
        val viewModel = screens.dashboard(saved)
        show(viewModel.state)
        viewModel.showPanel(CPU, width = 300)
        settle()
        return viewModel
    }

    private fun DashboardViewModel.content() = state.value as DashboardState.Content
}
