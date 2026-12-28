package org.dr460nf1r3.dragoneye.feature.settings.relay

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.RELAY_URL
import org.dr460nf1r3.dragoneye.feature.settings.SetupTags
import org.dr460nf1r3.dragoneye.feature.settings.form.FormField
import org.dr460nf1r3.dragoneye.feature.settings.form.FormProblem
import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileFormActions
import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileFormScreen
import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileFormState
import org.dr460nf1r3.dragoneye.feature.settings.form.toForm
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val PASTED = "pasted-token"

/** The user cannot read the token of a relay a second time, because the relay shows it only once. */
@RunWith(RobolectricTestRunner::class)
class PastedTokenTest {
    @get:Rule
    val compose = createComposeRule()

    private val editing = ProfileFormState.Editing(HOME.copy(relayUrl = RELAY_URL).toForm(), isNew = false)
    private var state by mutableStateOf<ProfileFormState>(editing)
    private val sent = mutableListOf<String>()

    @Before
    fun saveWithToken() {
        compose.setContent {
            Themed { ProfileFormScreen(state = state, actions = ProfileFormActions(onSave = sent::add)) }
        }
        compose.onNodeWithText("Relay token").performScrollTo().performTextInput(PASTED)
        save()
    }

    @Test
    fun `a token that was not saved stays for the next try`() {
        val failure = StackError.StorageFailed
        listOf(
            editing.copy(storageProblem = failure),
            editing.copy(problems = mapOf(FormField.CONFIRMATION_LIMIT to FormProblem.LOCKED)),
            editing.copy(relayProblem = RelayProblem.TokenNotSaved(failure)),
            editing.copy(isRelayTokenSaved = true, relayProblem = RelayProblem.TokenNotSaved(failure)),
        ).forEach { answer ->
            become(answer)
            save()
        }

        assertEquals(List(5) { PASTED }, sent)
    }

    @Test
    fun `a token that is saved or refused leaves the field`() {
        listOf(
            editing.copy(isRelayTokenSaved = true, relayProblem = RelayProblem.Failed(StackError.Unreachable)),
            editing.copy(relayProblem = RelayProblem.RefusedToken),
        ).forEach { answer ->
            become(answer)
            save()
            compose.onNodeWithText("Relay token").performScrollTo().performTextInput(PASTED)
        }
        become(ProfileFormState.Saved(HOME, isNew = false))
        become(editing)
        save()

        assertEquals(listOf(PASTED, "", "", ""), sent)
    }

    /** Another address can be another server, which must not get the token. */
    @Test
    fun `a token leaves the field when the address of the relay changes`() {
        become(editing.copy(storageProblem = StackError.StorageFailed))

        compose.onNodeWithText("Relay URL").performScrollTo().performTextReplacement("https://other.example.org")
        save()

        assertEquals(listOf(PASTED, ""), sent)
    }

    private fun become(answer: ProfileFormState) {
        listOf(ProfileFormState.Loading, answer).forEach { next ->
            state = next
            compose.waitForIdle()
        }
    }

    private fun save() {
        compose.onNodeWithTag(SetupTags.PROFILE_SAVE).performScrollTo().performClick()
    }
}
