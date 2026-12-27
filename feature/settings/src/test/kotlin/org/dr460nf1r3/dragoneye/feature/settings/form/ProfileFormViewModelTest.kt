package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.settings.DRAGON
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.NO_RELAY
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProfileFormViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val profiles = FakeProfileStore(HOME)
    private val sessions = FakeSessions()
    private val savedState = SavedStateHandle()

    @Before
    fun signIn() {
        sessions.setState(HOME.id, DRAGON)
    }

    @Test
    fun `a new profile is stored without data sources and with complete addresses`() =
        runTest {
            val viewModel = viewModel(id = null)

            viewModel.change(
                ProfileForm(
                    name = " Lab ",
                    oidc = OidcForm(issuer = "auth.lab.example ", clientId = "dragoneye"),
                    grafanaUrl = "https://lab.example/grafana",
                ),
            )
            viewModel.save(relayToken = "")

            val saved = viewModel.state.value as ProfileFormState.Saved
            val expected =
                HOME.copy(
                    id = saved.profile.id,
                    name = "Lab",
                    login = LoginMethod.Oidc(issuer = "https://auth.lab.example", clientId = "dragoneye"),
                    grafanaUrl = "https://lab.example/grafana",
                    prometheusUid = "",
                    alertmanagerUid = null,
                    lokiUid = null,
                )
            assertEquals(ProfileFormState.Saved(expected, isNew = true), saved)
            assertEquals(listOf(HOME, expected), profiles.profiles.first())
        }

    @Test
    fun `an incomplete form is not stored and names each problem`() =
        runTest {
            val viewModel = viewModel(id = null)
            val oidc = OidcForm(issuer = "http://auth.example", clientId = "x")
            val form = ProfileForm(name = " ", oidc = oidc, grafanaUrl = "https://a b")

            viewModel.change(form)
            viewModel.save(relayToken = "")

            val problems =
                mapOf(
                    FormField.NAME to FormProblem.MISSING,
                    FormField.ISSUER to FormProblem.NOT_HTTPS,
                    FormField.GRAFANA_URL to FormProblem.NOT_AN_ADDRESS,
                )
            assertEquals(ProfileFormState.Editing(form, isNew = true, problems), viewModel.state.value)
            assertEquals(listOf(HOME), profiles.profiles.first())

            viewModel.change(form.copy(name = "Lab"))

            assertEquals(problems - FormField.NAME, (viewModel.state.value as ProfileFormState.Editing).problems)
        }

    @Test
    fun `an address with a password or a query is refused`() {
        val userInfo = listOf("user", "secret").joinToString(":")
        listOf("https://$userInfo@auth.example", "https://auth.example?a=b", "https://", "auth example").forEach {
            assertEquals(it, FormProblem.NOT_AN_ADDRESS, OidcForm(issuer = it).problems()[FormField.ISSUER])
        }
    }

    @Test
    fun `a new name keeps the session and the data sources`() =
        runTest {
            edit { it.copy(name = "House") }

            assertEquals(listOf(HOME.copy(name = "House")), profiles.profiles.first())
            assertEquals(DRAGON, sessions.state(HOME.id).first())
        }

    @Test
    fun `another issuer or client ends the session`() =
        runTest {
            edit { it.copy(oidc = it.oidc.copy(issuer = "https://auth.other.example")) }
            assertEquals(SessionState.SignedOut, sessions.state(HOME.id).first())

            sessions.setState(HOME.id, DRAGON)
            edit { it.copy(oidc = it.oidc.copy(clientId = "other")) }
            assertEquals(SessionState.SignedOut, sessions.state(HOME.id).first())
        }

    @Test
    fun `another login method ends the session`() =
        runTest {
            edit { it.copy(method = FormMethod.SERVICE_ACCOUNT) }

            assertEquals(
                LoginMethod.ServiceAccount,
                profiles.profiles
                    .first()
                    .single()
                    .login,
            )
            assertEquals(SessionState.SignedOut, sessions.state(HOME.id).first())
        }

    @Test
    fun `a stored password never goes to another Grafana`() =
        runTest {
            profiles.save(HOME.copy(login = LoginMethod.Password))

            edit { it.copy(name = "House") }
            assertEquals(DRAGON, sessions.state(HOME.id).first())

            edit { it.copy(grafanaUrl = "https://other.example") }
            assertEquals(SessionState.SignedOut, sessions.state(HOME.id).first())
        }

    @Test
    fun `another Grafana needs a new choice of the data sources`() =
        runTest {
            profiles.save(HOME.copy(isLokiDeclined = true))

            edit { it.copy(grafanaUrl = "https://other.example") }

            val changed = profiles.profiles.first().single()
            assertEquals("", changed.prometheusUid)
            assertEquals(null, changed.alertmanagerUid)
            assertEquals(null, changed.lokiUid)
            assertEquals(false, changed.isLokiDeclined)
        }

    @Test
    fun `another name keeps the data sources, also the choice of none`() =
        runTest {
            edit { it.copy(name = "House") }
            assertEquals(listOf(HOME.copy(name = "House")), profiles.profiles.first())

            profiles.save(HOME.copy(lokiUid = null, isLokiDeclined = true))
            edit { it.copy(name = "House") }
            assertEquals(
                true,
                profiles.profiles
                    .first()
                    .single()
                    .isLokiDeclined,
            )
        }

    @Test
    fun `the text survives the end of the app`() {
        val typed = ProfileForm(name = "Lab", oidc = OidcForm(issuer = "auth.lab"), areUserCertificatesTrusted = true)

        viewModel(id = null).change(typed)

        assertEquals(ProfileFormState.Editing(typed, isNew = true), viewModel(id = null).state.value)
    }

    private fun edit(change: (ProfileForm) -> ProfileForm) {
        val viewModel =
            ProfileFormViewModel(
                id = HOME.id.value,
                profiles = profiles,
                sessions = sessions,
                relay = NO_RELAY,
                savedState = SavedStateHandle(),
            )
        viewModel.change(change((viewModel.state.value as ProfileFormState.Editing).form))
        viewModel.save(relayToken = "")
    }

    private fun viewModel(id: ProfileId?) =
        ProfileFormViewModel(
            id = id?.value,
            profiles = profiles,
            sessions = sessions,
            relay = NO_RELAY,
            savedState = savedState,
        )
}
