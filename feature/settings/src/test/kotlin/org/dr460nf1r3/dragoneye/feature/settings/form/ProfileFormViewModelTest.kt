package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.SilenceRules
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.feature.settings.CancellableProfileStore
import org.dr460nf1r3.dragoneye.feature.settings.ClosingSessions
import org.dr460nf1r3.dragoneye.feature.settings.DRAGON
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.NO_RELAY
import org.dr460nf1r3.dragoneye.feature.settings.saveChecks
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceUnlock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLocalNetworkAccess
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val OTHER_CLIENT = OidcForm(issuer = "https://auth.other.example", clientId = "other")

@RunWith(RobolectricTestRunner::class)
class ProfileFormViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val profiles = FakeProfileStore(HOME)
    private val sessions = FakeSessions()
    private val savedState = SavedStateHandle()
    private val localNetwork = FakeLocalNetworkAccess()
    private val appLock = FakeAppLockSettings()
    private val unlock = FakeDeviceUnlock()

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
            viewModel.save()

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
            viewModel.save()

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
    fun `the permitted feeds stay for a new name, but not for another Grafana`() =
        runTest {
            profiles.save(HOME.copy(feedHosts = setOf("feed.example.org")))

            edit { it.copy(name = "House") }
            assertEquals(
                setOf("feed.example.org"),
                profiles.profiles
                    .first()
                    .single()
                    .feedHosts,
            )
            edit { it.copy(grafanaUrl = "https://other.example") }

            assertEquals(
                emptySet<String>(),
                profiles.profiles
                    .first()
                    .single()
                    .feedHosts,
            )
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
    fun `another Grafana is stored also when the end of the session closes the form`() =
        runTest {
            lateinit var viewModel: ProfileFormViewModel
            viewModel =
                ProfileFormViewModel(
                    id = HOME.id.value,
                    profiles = CancellableProfileStore(profiles),
                    sessions = ClosingSessions(sessions) { viewModel.viewModelScope.cancel() },
                    relay = NO_RELAY,
                    checks = saveChecks(localNetwork, appLock, unlock),
                    savedState = savedState,
                )
            val form = (viewModel.state.value as ProfileFormState.Editing).form
            viewModel.change(form.copy(grafanaUrl = "https://other.example", method = FormMethod.PASSWORD))

            viewModel.save()

            assertEquals("https://other.example", profiles.active.first()?.grafanaUrl)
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

    /** The answer of Grafana can come after the user opened the form. */
    @Test
    fun `a data source that is stored while the form is open stays`() =
        runTest {
            profiles.save(HOME.copy(prometheusUid = "", alertmanagerUid = null, lokiUid = null))
            val viewModel = viewModel(HOME.id)

            profiles.save(HOME)
            viewModel.change(HOME.toForm().copy(name = "House"))
            viewModel.save()

            val expected = HOME.copy(name = "House")
            assertEquals(listOf(expected), profiles.profiles.first())
            assertEquals(ProfileFormState.Saved(expected, isNew = false), viewModel.state.value)
        }

    @Test
    fun `the text survives the end of the app`() {
        val typed = ProfileForm(name = "Lab", oidc = OidcForm(issuer = "auth.lab"), areUserCertificatesTrusted = true)

        viewModel(id = null).change(typed)

        assertEquals(ProfileFormState.Editing(typed, isNew = true), viewModel(id = null).state.value)
    }

    @Test
    fun `the app asks for the local network before it stores a new address there`() =
        runTest {
            localNetwork.blockedHosts += "nas.lab.example"

            val viewModel = edit { it.copy(grafanaUrl = "https://nas.lab.example:3000") }
            assertEquals(ProfileFormState.AskLocalNetwork("nas.lab.example"), viewModel.state.value)
            assertEquals(listOf(HOME), profiles.profiles.first())

            viewModel.continueSave()
            assertEquals(
                "https://nas.lab.example:3000",
                profiles.profiles
                    .first()
                    .single()
                    .grafanaUrl,
            )
            assertTrue(edit { it.copy(name = "House") }.state.value is ProfileFormState.Saved)
        }

    @Test
    fun `the servers of the login and of the relay can be in the local network too`() =
        runTest {
            localNetwork.blockedHosts += listOf("auth.lab.example", "relay.lab.example")
            val changes =
                listOf<(ProfileForm) -> ProfileForm>(
                    { it.copy(oidc = it.oidc.copy(issuer = "auth.lab.example/realm")) },
                    { it.copy(relayUrl = "relay.lab.example") },
                )

            val questions = changes.map { edit(it).state.value }

            assertEquals(localNetwork.blockedHosts.map(ProfileFormState::AskLocalNetwork), questions)
        }

    @Test
    fun `the numbers of the silences are stored`() =
        runTest {
            edit { it.copy(silences = SilenceRulesForm(minutes = " 90", limit = "0")) }

            assertEquals(SilenceRules(acknowledgementMinutes = 90, confirmationLimit = 0), storedRules())
        }

    @Test
    fun `a number that makes no sense is refused`() {
        val accepted = SilenceRulesForm().toRules()
        val texts = listOf("", "0", "1441", "1.5", "ten", "-1")

        val minutes = texts.map { SilenceRulesForm(minutes = it) }
        assertEquals(
            List(texts.size) { mapOf(FormField.ACKNOWLEDGEMENT to FormProblem.NOT_MINUTES) },
            minutes.map { it.problems() },
        )
        assertEquals(
            "the form still works while the user types",
            setOf(accepted),
            minutes.mapTo(mutableSetOf()) { it.toRules() },
        )
        assertEquals(
            listOf("", "1001", "-1"),
            listOf("", "0", "1000", "1001", "-1").filter { limit ->
                SilenceRulesForm(limit = limit).problems()[FormField.CONFIRMATION_LIMIT] == FormProblem.NOT_A_LIMIT
            },
        )
        assertEquals(
            setOf(FormField.ACKNOWLEDGEMENT),
            HOME
                .toForm()
                .copy(silences = minutes.first())
                .problems()
                .keys,
        )
    }

    @Test
    fun `with the app lock on, a higher limit needs an unlock`() =
        runTest {
            appLock.enabled.value = true
            unlock.result = UnlockResult.Dismissed
            val more: (ProfileForm) -> ProfileForm = { it.copy(silences = it.silences.copy(limit = "11")) }

            val refused = edit(more).state.value as ProfileFormState.Editing
            assertEquals(mapOf(FormField.CONFIRMATION_LIMIT to FormProblem.LOCKED), refused.problems)
            assertEquals(SilenceRules(), storedRules())

            edit { it.copy(silences = it.silences.copy(limit = "9")) }
            assertEquals("a lower limit protects more", 9, storedRules().confirmationLimit)
            assertEquals(1, unlock.requests)

            unlock.result = UnlockResult.Unlocked
            edit(more)
            assertEquals(11, storedRules().confirmationLimit)
        }

    /** With the old login, the password of the user would go to the new Grafana. */
    @Test
    fun `a phone that cannot end the session or save the profile says it and changes nothing`() =
        runTest {
            sessions.signOutError = StackError.StorageFailed
            assertEquals(StackError.StorageFailed, edit { it.copy(oidc = OTHER_CLIENT) }.editing().storageProblem)

            sessions.signOutError = null
            profiles.error = StackError.StorageFailed
            val viewModel = edit { it.copy(name = "House") }
            assertEquals(StackError.StorageFailed, viewModel.editing().storageProblem)
            assertEquals(listOf(HOME), profiles.profiles.first())

            profiles.error = null
            viewModel.save(relayToken = "")
            assertEquals(listOf(HOME.copy(name = "House")), profiles.profiles.first())
        }

    private fun ProfileFormViewModel.editing() = state.value as ProfileFormState.Editing

    private suspend fun storedRules() =
        profiles.profiles
            .first()
            .single()
            .silenceRules

    private fun edit(change: (ProfileForm) -> ProfileForm): ProfileFormViewModel =
        viewModel(HOME.id, SavedStateHandle()).apply {
            this.change(change(editing().form))
            save()
        }

    private fun viewModel(
        id: ProfileId?,
        savedState: SavedStateHandle = this.savedState,
    ) = ProfileFormViewModel(
        id = id?.value,
        profiles = profiles,
        sessions = sessions,
        relay = NO_RELAY,
        checks = saveChecks(localNetwork, appLock, unlock),
        savedState = savedState,
    )
}
