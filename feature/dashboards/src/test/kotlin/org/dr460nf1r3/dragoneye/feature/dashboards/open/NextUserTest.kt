package org.dr460nf1r3.dragoneye.feature.dashboards.open

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState
import org.dr460nf1r3.dragoneye.feature.dashboards.event.OWN
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelState
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.show
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.option
import org.dr460nf1r3.dragoneye.testing.fakes.startSession
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private val CPU = PanelKey("cpu")
private val JOB = VariableKey("job")
private val WEB = VariableValue.Chosen(listOf(option("web-1")))

/** Another user signs in to the profile before the shell closes the screens of the last one. */
class NextUserTest {
    @get:Rule
    val main = MainDispatcher()

    private val source = dashboard(row(panel("cpu"))).copy(isStarred = false)
    private val screens =
        ScreenEnvironment().apply {
            serve(source)
            catalog.dashboards += source
            sessions.startSession(SAMPLE_PROFILE.id, "dragon")
        }
    private val open get() = screens.viewer.panelStates.subscriptionCount.value
    private val openEvents get() = screens.viewer.shownEvents.subscriptionCount.value

    @Test
    fun `the dashboard asks for no panel and writes no star`() =
        runTest {
            val viewModel = screens.dashboard()
            show(viewModel.state)
            viewModel.showPanel(CPU, width = 300)
            viewModel.events.measure(400)
            settle()
            assertEquals(1, open)
            assertEquals(1, openEvents)

            screens.sessions.startSession(SAMPLE_PROFILE.id, "kim")
            settle()
            viewModel.setStarred(true)
            settle()

            assertEquals(DashboardState.Failed(StackError.NotFound), viewModel.state.value)
            assertEquals(0, open)
            assertEquals(0, openEvents)
            assertEquals(source, screens.catalog.dashboards.single())
        }

    @Test
    fun `the full screen asks for no panel`() =
        runTest {
            val viewModel = screens.panel("cpu")
            show(viewModel.state)
            viewModel.measure(samples = 1000, width = 300)
            settle()
            assertEquals(1, open)
            assertEquals(1, openEvents)

            screens.sessions.startSession(SAMPLE_PROFILE.id, "kim")
            settle()

            assertEquals(FullScreenPanelState.Failed(StackError.NotFound), viewModel.state.value)
            assertEquals(0, open)
            assertEquals(0, openEvents)
        }

    @Test
    fun `the events of the last user are gone`() =
        runTest {
            val viewModel = screens.dashboard()
            show(viewModel.state)
            viewModel.events.measure(400)
            screens.viewer.shownEvents.value = DashboardEvents(mapOf(CPU to listOf(OWN)))
            settle()
            assertEquals(mapOf(CPU to listOf(OWN)), kept().byPanel)

            screens.sessions.startSession(SAMPLE_PROFILE.id, "kim")
            settle()

            assertEquals(DashboardEvents(), kept())
        }

    @Test
    fun `the values of the variables of the last user are gone`() =
        runTest {
            val saved = SavedStateHandle()
            val viewModel = screens.dashboard(saved)
            show(viewModel.state)
            settle()
            viewModel.variables.choose(JOB, WEB)
            settle()
            assertEquals(WEB, saved.readChoices().selection.values["job"])

            screens.sessions.startSession(SAMPLE_PROFILE.id, "kim")
            settle()

            assertEquals(VariableSelection(), saved.readChoices().selection)
            val shared = screens.shared().choices.value
            assertEquals(VariableSelection(), shared.selection)
        }

    private fun kept(): DashboardEvents {
        val shared = screens.shared()
        return shared.events.events
    }
}
