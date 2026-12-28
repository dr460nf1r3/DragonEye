package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.SIGNED_IN
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.customVariable
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState
import org.dr460nf1r3.dragoneye.feature.dashboards.resolved
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.show
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.signedInAs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

private val YESTERDAY = TimeWindow(from = "now-1d/d", to = "now-1d/d")

class DashboardLoaderTest {
    @get:Rule
    val main = MainDispatcher()

    private val source = dashboard()
    private val screens = ScreenEnvironment().apply { serve(source) }
    private val seen = screens.viewer.earlierResolutions

    init {
        screens.viewer.resolution = { dashboard, _ ->
            Outcome
                .Success(resolved(dashboard, customVariable("job", listOf("node"))))
        }
    }

    @Test
    fun `each change gives the engine the result from before it`() =
        runTest {
            val viewModel = screens.dashboard()
            show(viewModel.state)
            viewModel.choose("job", VariableValue.All)
            settle()
            viewModel.show(YESTERDAY)
            settle()

            val variables = resolved(source, customVariable("job", listOf("node")))
            val chosen = VariableSelection(mapOf("job" to VariableValue.All))
            val expected =
                listOf(
                    null,
                    EarlierResolution(variables, VariableSelection(), source.window),
                    EarlierResolution(variables, chosen, source.window),
                )
            assertEquals(expected, seen)
        }

    @Test
    fun `a dashboard that opens again has no result from before`() =
        runTest {
            show(screens.dashboard().state)
            screens.sessions.setState(SAMPLE_PROFILE.id, SessionState.SignedOut)
            settle()
            screens.sessions.setState(SAMPLE_PROFILE.id, SIGNED_IN)
            settle()

            assertEquals(3, seen.size)
            assertNull(seen.last())
        }

    @Test
    fun `the next user gets neither the dashboard nor the choices of the user before`() =
        runTest {
            val viewModel = screens.dashboard()
            show(viewModel.state)
            viewModel.choose("job", VariableValue.All)
            viewModel.setStarred(false)
            settle()

            screens.viewer.opened = Outcome.Failure(StackError.Unreachable)
            screens.sessions.setState(SAMPLE_PROFILE.id, signedInAs("other"))
            settle()
            assertEquals(DashboardState.Failed(StackError.Unreachable), viewModel.state.value)

            screens.serve(source)
            viewModel.refresh()
            settle()
            assertNull("No result of the user before", seen.last())
            assertEquals(VariableSelection(), screens.viewer.selections.last())
            assertEquals(source.isStarred, (viewModel.state.value as DashboardState.Content).isStarred)
        }
}
