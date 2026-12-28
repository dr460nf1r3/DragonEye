package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.data
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.ready
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.feature.dashboards.serveOnlyKept
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.show
import org.dr460nf1r3.dragoneye.feature.dashboards.snapshot
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Duration

private val CPU = PanelKey("cpu")

class DashboardOfflineTest {
    @get:Rule
    val main = MainDispatcher()

    private val source = dashboard(row(panel("cpu")))
    private val screens = ScreenEnvironment().apply { serve(source) }
    private val viewer = screens.viewer

    @Test
    fun `a dashboard without a connection shows the snapshot and its age`() =
        runTest {
            val takenAt = NOW - Duration.ofMinutes(20)
            viewer.serveOnlyKept(snapshot(source, panels = mapOf(CPU to data()), takenAt = takenAt))
            val viewModel = open()

            val content = viewModel.content()
            assertEquals(StackError.Unreachable, content.problem)
            assertEquals(DataTime(takenAt, isOutdated = true), content.time)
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
    fun `another network loads an offline dashboard one more time`() =
        runTest {
            viewer.serveOnlyKept(snapshot(source, panels = mapOf(CPU to data())))
            val viewModel = open()

            screens.serve(source)
            settle()
            assertEquals("Nothing asks without a reason", StackError.Unreachable, viewModel.content().problem)

            screens.network.change(NetworkState.CONNECTED)
            settle()
            assertNull(viewModel.content().snapshot)
            assertNull(viewModel.content().problem)
        }

    @Test
    fun `a user who lost the right sees nothing of the kept dashboard`() =
        runTest {
            viewer.serveOnlyKept(snapshot(source, panels = mapOf(CPU to data())))
            val viewModel = open()
            assertEquals(source.title, viewModel.content().title)

            viewer.opened = Outcome.Failure(StackError.Forbidden(null))
            viewModel.refresh()
            settle()

            assertEquals(DashboardState.Failed(StackError.Forbidden(null)), viewModel.state.value)
        }

    @Test
    fun `the time of the screen is the one of its newest panel`() =
        runTest {
            val disk = PanelKey("disk")
            screens.serve(source)
            val old = ready().copy(readAt = NOW - Duration.ofMinutes(20))
            viewer.panelStates.value = mapOf(CPU to ready(), disk to old)
            val content = open().content()

            assertEquals(DataTime(NOW), content.time)
            assertEquals(listOf(false, true), listOf(CPU, disk).map(content::isOlder))
        }

    /** Grafana answers and its Prometheus does not. A panel that is not on the screen has no part in the last refresh. */
    @Test
    fun `the time is outdated if no panel on the screen has a new answer`() =
        runTest {
            val disk = PanelKey("disk")
            val memory = PanelKey("memory")
            screens.serve(dashboard(row(panel("cpu"), panel("disk"), panel("memory"))))
            viewer.panelStates.value = mapOf(CPU to ready(), disk to ready(), memory to ready())
            val viewModel = open()
            listOf(CPU, disk, memory).forEach { viewModel.showPanel(it, 300) }
            settle()
            viewModel.showPanel(memory, null)
            settle()
            assertEquals(DataTime(NOW), viewModel.content().time)

            val error = PanelState.Failed(StackError.QueryFailed("bad gateway"))
            viewer.panelStates.value = mapOf(CPU to ready(), disk to error)
            settle()
            assertEquals("One panel has a new answer", DataTime(NOW), viewModel.content().time)

            viewer.panelStates.value = mapOf(CPU to error, disk to error)
            settle()
            assertEquals(DataTime(NOW, isOutdated = true), viewModel.content().time)
            assertNull("The panels show the error", viewModel.content().problem)
        }

    private fun TestScope.open(): DashboardViewModel = screens.dashboard().also { show(it.state) }

    private fun DashboardViewModel.content() = state.value as DashboardState.Content
}
