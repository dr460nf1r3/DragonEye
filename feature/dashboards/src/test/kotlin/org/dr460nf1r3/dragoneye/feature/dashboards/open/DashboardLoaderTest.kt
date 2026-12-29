package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.SIGNED_IN
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardViewModel
import org.dr460nf1r3.dragoneye.feature.dashboards.resolved
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.show
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.fakes.option
import org.dr460nf1r3.dragoneye.testing.fakes.queryVariable
import org.dr460nf1r3.dragoneye.testing.fakes.signedInAs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val YESTERDAY = TimeWindow(from = "now-1d/d", to = "now-1d/d")

class DashboardLoaderTest {
    @get:Rule
    val main = MainDispatcher()

    private val source = dashboard()
    private val screens = ScreenEnvironment().apply { serve(source) }
    private val job = customVariable("job", listOf("node"))
    private val selections = mutableListOf<VariableSelection>()
    private val seen = screens.viewer.earlierResolutions

    init {
        screens.viewer.resolution = { dashboard, selection ->
            selections += selection
            Outcome.Success(resolved(dashboard, job))
        }
    }

    @Test
    fun `each change gives the engine the result from before it`() =
        runTest {
            val viewModel = screens.dashboard()
            show(viewModel.state)
            viewModel.variables.choose(VariableKey("job"), VariableValue.All)
            settle()
            viewModel.show(YESTERDAY)
            settle()

            val variables = resolved(source, job)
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
            viewModel.variables.choose(VariableKey("job"), VariableValue.All)
            viewModel.setStarred(false)
            settle()

            val asked = seen.size
            screens.sessions.setState(SAMPLE_PROFILE.id, signedInAs("other"))
            settle()
            viewModel.refresh()
            settle()
            assertEquals(DashboardState.Failed(StackError.NotFound), viewModel.state.value)
            assertEquals("the app closes this screen", asked, seen.size)

            show(screens.dashboard().state)
            settle()
            assertNull("No result of the user before", seen.last())
            assertEquals(VariableSelection(), screens.viewer.selections.last())
        }

    @Test
    fun `the screen shows the variables that are there before the last one`() =
        runTest {
            val answers = Channel<List<ResolvedVariable>>()
            screens.viewer.steps = answers.receiveAsFlow().map { resolved(source, *it.toTypedArray()) }
            val viewModel = screens.dashboard()
            show(viewModel.state)

            answers.send(listOf(job.copy(isLoading = true)))
            settle()
            assertEquals(listOf(true), viewModel.variables().map { it.isLoading })

            answers.close()
            settle()
            assertEquals(listOf(job), viewModel.variables())
        }

    @Test
    fun `a try again asks for all options and keeps the values`() =
        runTest {
            val viewModel = screens.dashboard()
            show(viewModel.state)
            viewModel.variables.choose(VariableKey("job"), VariableValue.All)
            settle()
            val before = seen.size

            viewModel.variables.retry()
            settle()

            assertEquals(before + 1, seen.size)
            assertNull(seen.last())
            assertEquals(VariableValue.All, selections.last().values["job"])
        }

    @Test
    fun `a refresh loads the variables that follow the time, and the screen gets a new value`() =
        runTest {
            val pods = queryVariable("pod", query = "label_values(pod)").copy(hasTimeRefresh = true)
            val timed = source.copy(variables = listOf(pods), refresh = 1.minutes)
            screens.serve(timed)
            val viewModel = screens.dashboard()
            show(viewModel.state)
            var value = "p1"
            screens.viewer.resolution =
                { dashboard, _ -> Outcome.Success(resolved(dashboard, job.copy(value = chosen(value)))) }

            viewModel.refresh()
            settle()
            assertEquals(listOf(null, true), seen.map { it?.isRefresh })
            assertEquals(listOf("p1"), viewModel.variables().map { it.text() })

            value = "p2"
            advanceTimeBy(61.seconds)
            assertEquals(3, seen.size)
            assertEquals(listOf("p2"), viewModel.variables().map { it.text() })

            viewModel.refreshEvery(null)
            advanceTimeBy(10.minutes)
            assertEquals("Without a refresh interval nothing loads", 3, seen.size)
        }

    @Test
    fun `a refresh that fails or that brings nothing new does not touch the variables`() =
        runTest {
            val pods = queryVariable("pod", query = "label_values(pod)").copy(hasTimeRefresh = true)
            screens.serve(source.copy(variables = listOf(pods)))
            val viewModel = screens.dashboard()
            show(viewModel.state)
            val before = viewModel.state.value
            screens.viewer.resolution = { _, _ -> Outcome.Failure(StackError.Unreachable) }

            viewModel.refresh()
            settle()

            assertEquals(2, seen.size)
            assertEquals(before, viewModel.state.value)
        }

    @Test
    fun `a refresh does not load variables without a relation to the time`() =
        runTest {
            val viewModel = screens.dashboard()
            show(viewModel.state)

            viewModel.refresh()
            settle()

            assertEquals(1, seen.size)
        }

    private fun chosen(value: String) = VariableValue.Chosen(listOf(option(value)))

    private fun ResolvedVariable.text() = (value as VariableValue.Chosen).options.joinToString { it.value }

    private fun DashboardViewModel.variables() = (state.value as DashboardState.Content).variables
}
