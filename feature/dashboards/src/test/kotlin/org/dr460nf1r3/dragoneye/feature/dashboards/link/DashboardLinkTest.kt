package org.dr460nf1r3.dragoneye.feature.dashboards.link

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Dashboards
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.OneDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.toWindow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.feature.dashboards.LAST_3_HOURS
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardViewModel
import org.dr460nf1r3.dragoneye.feature.dashboards.open
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.shown
import org.dr460nf1r3.dragoneye.feature.dashboards.resolved
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.show
import org.dr460nf1r3.dragoneye.feature.dashboards.summary
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.Duration

private val YESTERDAY = TimeWindow(from = "now-1d/d", to = "now-1d/d")
private val ONE_JOB = DashboardStart(YESTERDAY, VariableSelection(mapOf("job" to valueOf("node"))))

private fun valueOf(text: String) = VariableValue.Chosen(listOf(VariableOption(text = text, value = text)))

/** The two ends of a link: the dashboard that has it, and the one that opens. */
class DashboardLinkTest {
    @get:Rule
    val main = MainDispatcher()

    private val source = dashboard()
    private val screens = ScreenEnvironment().apply { serve(source) }
    private val selections = mutableListOf<VariableSelection>()

    init {
        screens.viewer.resolution = { source, selection ->
            selections += selection
            Outcome.Success(resolved(source))
        }
    }

    @Test
    fun `starts with the time and the values of the link and asks only once`() =
        runTest {
            val viewModel = screens.open(start = ONE_JOB)

            assertEquals(YESTERDAY, viewModel.content().window)
            assertEquals(listOf(ONE_JOB.selection), selections)
        }

    @Test
    fun `the later choice of the user survives the end of the process`() =
        runTest {
            val saved = SavedStateHandle()
            screens.open(saved, ONE_JOB).show(LAST_3_HOURS)
            settle()
            screens.endProcess()

            assertEquals(LAST_3_HOURS, screens.open(saved, ONE_JOB).content().window)
        }

    @Test
    fun `a link to the same dashboard changes only what it says`() =
        runTest {
            val viewModel = screens.open(start = ONE_JOB)
            val other = DashboardStart(selection = VariableSelection(mapOf("site" to VariableValue.All)))

            viewModel.follow(ResolvedLink("Other values", OneDashboard(UID, other)))
            settle()

            assertEquals(YESTERDAY, viewModel.content().window)
            assertEquals(mapOf("job" to valueOf("node"), "site" to VariableValue.All), selections.last().values)
        }

    @Test
    fun `the way back from a second visit keeps the choices for the panels`() =
        runTest {
            val first = screens.open(start = ONE_JOB)
            val window = TimeWindow(from = "now-2h", to = "now")
            val second = screens.open(start = DashboardStart(window))
            ViewModelStore().apply { put("second", second) }.clear()

            val panel = screens.panel("cpu")
            show(panel.state)

            assertEquals(window, first.content().window)
            assertEquals(window, screens.viewer.windows.last())
        }

    @Test
    fun `a link to a panel gives its time to the panel, and the dashboard behind it gets the later choice`() =
        runTest {
            screens.serve(dashboard(row(panel("cpu"))))
            val panel = screens.panel("cpu", start = ONE_JOB)
            show(panel.state)
            settle()
            val shown = panel.state.value.shown()
            assertEquals(YESTERDAY, shown?.run { dashboard.window })
            assertEquals(listOf(ONE_JOB.selection), selections)

            val hour = TimeRange(start = NOW - Duration.ofHours(1), end = NOW)
            panel.zoomTo(hour)
            panel.applyRange()

            assertEquals(hour.toWindow(), screens.open().content().window)
        }

    @Test
    fun `finds the other dashboards with all tags`() =
        runTest {
            screens.catalog.summaries +=
                listOf(
                    summary(UID, tags = listOf("os", "test")),
                    summary("one tag", tags = listOf("os")),
                    summary("network", title = "network", tags = listOf("os", "test")),
                    summary("disks", title = "Disks", tags = listOf("test", "more", "os")),
                )
            val viewModel = screens.open()

            viewModel.follow(ResolvedLink("Linux", Dashboards(listOf("os", "test"), ONE_JOB)))
            assertEquals(LinkedDashboards.Loading("Linux"), viewModel.linked.value)
            settle()

            val found = checkNotNull(viewModel.linked.value) as LinkedDashboards.Found
            assertEquals(listOf("disks", "network"), found.dashboards.map { it.uid })
            assertEquals(ONE_JOB, found.start)
        }

    @Test
    fun `a closed choice does not open again when the answer comes`() =
        runTest {
            val viewModel = screens.open()
            viewModel.follow(ResolvedLink("Linux", Dashboards(emptyList(), DashboardStart())))
            viewModel.follow(null)
            settle()

            assertNull(viewModel.linked.value)
        }

    @Test
    fun `the choice shows why there are no dashboards`() =
        runTest {
            val viewModel = screens.open()
            screens.catalog.error = StackError.Unreachable

            viewModel.follow(ResolvedLink("Linux", Dashboards(emptyList(), DashboardStart())))
            settle()

            assertEquals(LinkedDashboards.Failed("Linux", StackError.Unreachable), viewModel.linked.value)
        }

    private fun DashboardViewModel.content() = state.value as DashboardState.Content
}
