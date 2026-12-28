package org.dr460nf1r3.dragoneye.feature.settings.relay

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.RELAY_URL
import org.dr460nf1r3.dragoneye.feature.settings.SetupTags
import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileFormRoute
import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileFormViewModel
import org.dr460nf1r3.dragoneye.feature.settings.saveChecks
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertHistory
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayAccountSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayTokens
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_ACCOUNT
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val OLD = "old-token"
private const val NEW = "new-token"

/** The user cannot read the token of a relay a second time, because the relay shows it only once. */
@RunWith(RobolectricTestRunner::class)
class PastedTokenTest {
    @get:Rule
    val compose = createComposeRule()

    private val restoration = StateRestorationTester(compose)
    private val connected = HOME.copy(relayUrl = RELAY_URL)
    private val tokens = FakeRelayTokens()
    private val savedState = SavedStateHandle()
    private val sent = mutableListOf<String?>()
    private val accounts =
        FakeRelayAccountSource {
            sent += tokens.tokenOf(HOME.id)
            Outcome.Success(SAMPLE_ACCOUNT)
        }
    private var viewModel by mutableStateOf<ProfileFormViewModel?>(null)
    private var closed = 0

    @Before
    fun failToSave() {
        runBlocking { tokens.save(connected, OLD) }
        viewModel = open()
        restoration.setContent {
            viewModel?.let { ProfileFormRoute(id = "home", onBack = { closed++ }, onAdd = {}, viewModel = it) }
        }
        tokens.error = StackError.StorageFailed
        field().performTextInput(NEW)
        compose.onNodeWithTag(SetupTags.PROFILE_SAVE).performScrollTo().performClick()
        text("This token is not saved yet").assertIsDisplayed()
        sent.clear()
    }

    @Test
    fun `a rotation does not replace the new token by the old one`() {
        restoration.emulateSavedInstanceStateRestore()

        text("Try again").performClick()
        text("This token is not saved yet").assertIsDisplayed()
        tokens.error = null
        text("Try again").performClick()

        compose.waitForIdle()
        assertEquals(listOf<String?>(NEW), sent)
        assertEquals(1, closed)
    }

    @Test
    fun `an empty field asks for the token again and does not use the old one`() {
        field().performTextClearance()

        text("Enter the token again").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertDoesNotExist()
        compose.onNodeWithTag(SetupTags.PROFILE_SAVE).assertIsNotEnabled()
        compose.runOnIdle { viewModel?.save() }

        compose.waitForIdle()
        assertEquals(emptyList<String?>() to 0, sent to closed)
        text("Continue anyway").performClick()
        compose.waitForIdle()
        assertEquals(OLD to 1, tokens.tokenOf(HOME.id) to closed)
    }

    /** Android never gets the token for the saved state, so the new process does not know it. The old one is saved. */
    @Test
    fun `the form says nothing about a pasted token after the end of the process`() {
        viewModel = null
        compose.waitForIdle()
        viewModel = open()
        restoration.emulateSavedInstanceStateRestore()

        assertEquals("", field().fetchSemanticsNode().config[SemanticsProperties.InputText].text)
        text("The token of the user anna is saved. Enter another one to replace it.").assertIsDisplayed()
        listOf("This token is not saved yet", "Enter the token again", "Continue anyway").forEach {
            compose.onNodeWithText(it).assertDoesNotExist()
        }
    }

    private fun field() = text("Relay token")

    private fun text(text: String) = compose.onNodeWithText(text).performScrollTo()

    private fun open() =
        ProfileFormViewModel(
            id = HOME.id.value,
            profiles = FakeProfileStore(connected),
            sessions = FakeSessions(),
            relay = RelaySetup(tokens, accounts, FakeAlertHistory { error("The relay has users") }),
            checks = saveChecks(),
            savedState = savedState,
        )
}
