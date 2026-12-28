package org.dr460nf1r3.dragoneye.feature.settings.relay

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.ClosingSessions
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.RELAY_URL
import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileForm
import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileFormState
import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileFormViewModel
import org.dr460nf1r3.dragoneye.feature.settings.form.toForm
import org.dr460nf1r3.dragoneye.feature.settings.saveChecks
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertHistory
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayAccountSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayTokens
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_ACCOUNT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val PASTED = "pasted-token"
private const val NEW = "new-token"
private const val OTHER_URL = "https://other.example.org"

@RunWith(RobolectricTestRunner::class)
class ProfileFormRelayTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val connected = HOME.copy(relayUrl = RELAY_URL)
    private val works = Outcome.Success(SAMPLE_ACCOUNT)
    private val tokens = FakeRelayTokens()
    private val accounts = FakeRelayAccountSource { works }
    private val history = FakeAlertHistory { error("The relay has users") }
    private val savedState = SavedStateHandle()
    private var profiles = FakeProfileStore(HOME)
    private var sessions: Sessions = FakeSessions()
    private val ProfileFormViewModel.editing: ProfileFormState.Editing
        get() = state.value as ProfileFormState.Editing

    @Test
    fun `saves the token for the new address and asks the relay with it`() =
        runTest {
            var tokenAtCheck: String? = null
            accounts.answer = {
                tokenAtCheck = tokens.tokenOf(HOME.id)
                works
            }
            val viewModel = open()

            viewModel.edit { it.copy(relayUrl = "relay.example.org") }
            viewModel.save(PASTED)

            assertEquals(ProfileFormState.Saved(connected, isNew = false), viewModel.state.value)
            assertEquals(listOf(connected), profiles.profiles.first())
            assertEquals(PASTED, tokenAtCheck)
            assertTrue(tokens.isSaved(connected).first())
        }

    @Test
    fun `the form says that a token is saved but does not have it`() =
        runTest {
            connect()
            val viewModel = open()

            assertEquals(
                ProfileFormState.Editing(
                    form = connected.toForm(),
                    isNew = false,
                    isRelayTokenSaved = true,
                    relayAccount = SAMPLE_ACCOUNT,
                ),
                viewModel.state.value,
            )
            assertFalse(PASTED in "${viewModel.state.value}")
        }

    @Test
    fun `keeps a saved token without another check`() =
        runTest {
            connect()
            val viewModel = open()

            viewModel.edit { it.copy(name = "House") }
            viewModel.save("")

            assertTrue(viewModel.state.value is ProfileFormState.Saved)
            assertEquals(PASTED, tokens.tokenOf(HOME.id))
            assertEquals("Only the open form asks for the user", 1, accounts.requests)
        }

    @Test
    fun `another relay needs its own token`() =
        runTest {
            connect()
            val viewModel = open()

            viewModel.edit { it.copy(relayUrl = OTHER_URL) }
            assertFalse(viewModel.editing.isRelayTokenSaved)
            viewModel.edit { it.copy(relayUrl = RELAY_URL) }
            assertTrue(viewModel.editing.isRelayTokenSaved)

            viewModel.edit { it.copy(relayUrl = OTHER_URL) }
            viewModel.save("")

            assertEquals(RelayProblem.MissingToken, viewModel.editing.relayProblem)
            assertEquals("The old token has no use", null, tokens.tokenOf(HOME.id))
            assertEquals("Only the open form asks for the user", 1, accounts.requests)
        }

    /** `Sessions.signOut` deletes the token of the relay too. */
    @Test
    fun `another login method needs the token again`() =
        runTest {
            connect()
            val viewModel = open()

            viewModel.edit { it.copy(oidc = it.oidc.copy(clientId = "other")) }

            assertFalse(viewModel.editing.isRelayTokenSaved)
        }

    /** The sign-out comes before the write, so the token is gone although nothing is saved. */
    @Test
    fun `a save that fails after the sign-out asks for the token again`() =
        runTest {
            connect()
            sessions = ClosingSessions(sessions) { tokens.delete(HOME.id) }
            val viewModel = open()
            viewModel.edit { it.copy(oidc = it.oidc.copy(clientId = "other")) }
            profiles.error = StackError.StorageFailed
            viewModel.save("")

            viewModel.edit { connected.toForm() }

            assertEquals(false to null, viewModel.editing.isRelayTokenSaved to viewModel.editing.relayAccount)
        }

    @Test
    fun `an empty address deletes the token`() =
        runTest {
            connect()
            val viewModel = open()

            viewModel.edit { it.copy(relayUrl = "") }
            viewModel.save(PASTED)

            assertEquals(ProfileFormState.Saved(HOME, isNew = false), viewModel.state.value)
            assertEquals(null, tokens.tokenOf(HOME.id))
        }

    @Test
    fun `a refused token is deleted and not in the state`() =
        runTest {
            accounts.answer = { Outcome.Failure(StackError.Forbidden("Not the token of the relay")) }
            val viewModel = open()

            viewModel.edit { it.copy(relayUrl = RELAY_URL) }
            viewModel.save(PASTED)

            val expected =
                ProfileFormState.Editing(
                    form = connected.toForm(),
                    isNew = false,
                    relayProblem = RelayProblem.RefusedToken,
                )
            assertEquals(expected, viewModel.state.value)
            assertEquals(null, tokens.tokenOf(HOME.id))
            assertEquals("The profile is stored", listOf(connected), profiles.profiles.first())
        }

    /** Such a relay has no accounts, so only a query of the history needs the token. */
    @Test
    fun `a relay from before its users proves the token with the history`() =
        runTest {
            accounts.answer = { Outcome.Failure(StackError.NotFound) }
            history.answer = { Outcome.Failure(StackError.Forbidden("Not the token of the relay")) }
            profiles = FakeProfileStore(connected)
            val viewModel = open()

            viewModel.save("wrong")
            assertEquals(RelayProblem.RefusedToken, viewModel.editing.relayProblem)

            history.answer = { Outcome.Success(HistoryPage(emptyList(), next = null)) }
            viewModel.save(PASTED)
            assertTrue(viewModel.state.value is ProfileFormState.Saved)
        }

    @Test
    fun `a text that is not a token is refused without a check`() =
        runTest {
            tokens.error = StackError.Malformed("The text cannot be a token")
            profiles = FakeProfileStore(connected)
            val viewModel = open()

            viewModel.save("two words")

            assertEquals(RelayProblem.NotAToken, viewModel.editing.relayProblem)
            assertEquals(0, accounts.requests)
        }

    /** The old token can work, so its answer says nothing about the new one. */
    @Test
    fun `a new token that cannot be saved is not mistaken for the old one`() =
        runTest {
            connect()
            val viewModel = open()
            tokens.error = StackError.StorageFailed

            viewModel.save(NEW)
            assertEquals(RelayProblem.TokenNotSaved(StackError.StorageFailed), viewModel.editing.relayProblem)
            assertEquals(PASTED, tokens.tokenOf(HOME.id))

            tokens.error = null
            viewModel.save(NEW)
            assertTrue(viewModel.state.value is ProfileFormState.Saved)
            assertEquals(NEW, tokens.tokenOf(HOME.id))
        }

    @Test
    fun `tries again to delete a token that is still there`() =
        runTest {
            connect()
            tokens.error = StackError.StorageFailed
            val viewModel = open()
            viewModel.edit { it.copy(relayUrl = "") }
            viewModel.save("")
            assertEquals(RelayProblem.Failed(StackError.StorageFailed), viewModel.editing.relayProblem)

            tokens.error = null
            viewModel.save("")

            assertTrue(viewModel.state.value is ProfileFormState.Saved)
            assertEquals(null, tokens.tokenOf(HOME.id))
        }

    @Test
    fun `asks a relay again that did not answer`() =
        runTest {
            accounts.answer = { Outcome.Failure(StackError.Unreachable) }
            val viewModel = open()
            viewModel.edit { it.copy(relayUrl = RELAY_URL) }
            viewModel.save(PASTED)
            assertEquals(RelayProblem.Failed(StackError.Unreachable), viewModel.editing.relayProblem)
            assertTrue("The token can be correct", viewModel.editing.isRelayTokenSaved)

            viewModel.save("")
            assertEquals(2, accounts.requests)
            viewModel.edit { it.copy(name = "House") }
            assertEquals("The answer belongs to the old form", null, viewModel.editing.relayProblem)
            accounts.answer = { works }
            viewModel.save("")

            assertEquals(3, accounts.requests)
            assertEquals(ProfileFormState.Saved(connected.copy(name = "House"), isNew = false), viewModel.state.value)
        }

    @Test
    fun `the user can continue without the relay`() =
        runTest {
            accounts.answer = { Outcome.Failure(StackError.Unreachable) }
            val viewModel = open()
            viewModel.skipRelay()
            assertTrue("There is nothing to skip", viewModel.state.value is ProfileFormState.Editing)
            viewModel.edit { it.copy(relayUrl = RELAY_URL) }
            viewModel.save(PASTED)

            viewModel.skipRelay()

            assertEquals(ProfileFormState.Saved(connected, isNew = false), viewModel.state.value)
        }

    /** Android can also end the app between the two attempts. */
    @Test
    fun `a new profile is stored only once`() =
        runTest {
            profiles = FakeProfileStore()
            val viewModel = open(id = null)
            viewModel.change(connected.toForm())
            viewModel.save("")
            assertEquals(RelayProblem.MissingToken, viewModel.editing.relayProblem)

            val restarted = open(id = null)
            restarted.save(PASTED)

            val stored = profiles.profiles.first().single()
            assertEquals(ProfileFormState.Saved(stored, isNew = true), restarted.state.value)
            assertEquals(PASTED, tokens.tokenOf(stored.id))
        }

    private suspend fun connect() {
        profiles = FakeProfileStore(connected)
        tokens.save(connected, PASTED)
    }

    private fun open(id: String? = HOME.id.value) =
        ProfileFormViewModel(
            id = id,
            profiles = profiles,
            sessions = sessions,
            relay = RelaySetup(tokens, accounts, history),
            checks = saveChecks(),
            savedState = savedState,
        )

    private fun ProfileFormViewModel.edit(edit: (ProfileForm) -> ProfileForm) = change(edit(editing.form))
}
