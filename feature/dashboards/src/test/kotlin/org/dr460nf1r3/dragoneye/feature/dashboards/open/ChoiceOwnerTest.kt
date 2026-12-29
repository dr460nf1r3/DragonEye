package org.dr460nf1r3.dragoneye.feature.dashboards.open

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.dashboards.SIGNED_IN
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState
import org.dr460nf1r3.dragoneye.feature.dashboards.open
import org.dr460nf1r3.dragoneye.feature.dashboards.resolved
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.fakes.option
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private val JOB = VariableKey("job")
private val OTHER = SAMPLE_PROFILE.copy(id = ProfileId("other"), name = "Other")
private val LAST_DAY = TimeWindow(from = "now-1d", to = "now")

/** The values of a variable can be names of hosts, so only the user who chose them gets them. */
class ChoiceOwnerTest {
    @get:Rule
    val main = MainDispatcher()

    private val source = dashboard()
    private val profiles = FakeProfileStore(SAMPLE_PROFILE, OTHER)
    private val screens = ScreenEnvironment(profiles).apply { serve(source) }
    private val selections = mutableListOf<VariableSelection>()

    init {
        screens.sessions.setState(OTHER.id, SIGNED_IN)
        screens.viewer.resolution = { dashboard, selection ->
            selections += selection
            Outcome.Success(resolved(dashboard, customVariable("job", listOf("node", "mysql"))))
        }
    }

    @Test
    fun `the same dashboard of another profile starts without the choices of the first one`() =
        runTest {
            val viewModel = screens.open()
            viewModel.variables.choose(JOB, chosen("node"))
            viewModel.show(LAST_DAY)
            settle()

            profiles.activate(OTHER.id)
            val next = screens.open()
            assertEquals(VariableSelection(), selections.last())
            assertEquals(source.window, (next.state.value as DashboardState.Content).window)

            next.variables.choose(VariableKey("host"), chosen("db"))
            settle()
            assertEquals(setOf("host"), keptOf(OTHER)?.run { values.keys })
            assertEquals(setOf("job"), keptOf(SAMPLE_PROFILE)?.run { values.keys })
        }

    @Test
    fun `a link for another profile gives its values to the dashboard that is already open`() =
        runTest {
            screens.open().variables.choose(VariableKey("host"), chosen("db"))
            settle()

            profiles.activate(OTHER.id)
            val link = VariableSelection(mapOf("job" to chosen("mysql")))
            screens.open(start = DashboardStart(window = LAST_DAY, selection = link))

            assertEquals(link, selections.last())
        }

    @Test
    fun `only the same user has the choices again after a login`() =
        runTest {
            screens.open().variables.choose(JOB, chosen("node"))
            settle()

            signInAgain("dragon")
            assertEquals(mapOf("job" to chosen("node")), selections.last().values)

            signInAgain("guest")
            screens.open()
            assertEquals(VariableSelection(), selections.last())
        }

    @Test
    fun `the choices that Android kept for a screen are only for their owner`() =
        runTest {
            val saved = SavedStateHandle()
            screens.open(saved).variables.choose(JOB, chosen("node"))
            settle()

            screens.endProcess()
            profiles.activate(OTHER.id)
            screens.open(saved)

            assertEquals(VariableSelection(), selections.last())
        }

    // The device deletes what it kept at each sign-out.
    private fun TestScope.signInAgain(login: String) {
        screens.sessions.setState(SAMPLE_PROFILE.id, SessionState.SignedOut)
        runBlocking { screens.choices.delete(SAMPLE_PROFILE, UID) }
        screens.sessions
            .setState(SAMPLE_PROFILE.id, SessionState.SignedIn(UserIdentity(login, displayName = null, email = null)))
        settle()
    }

    private fun chosen(value: String) = VariableValue.Chosen(listOf(option(value)))

    private fun keptOf(profile: Profile): VariableSelection? = runBlocking { screens.choices.read(profile, UID) }
}
