package org.dr460nf1r3.dragoneye.feature.assistant.instructions

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.assistant.FakeAssistantSettings
import org.dr460nf1r3.dragoneye.feature.assistant.PromptTexts
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.own
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val DEFAULT = "Find the cause."

@RunWith(RobolectricTestRunner::class)
class InstructionsViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val home = SAMPLE_PROFILE.id
    private val settings = FakeAssistantSettings()
    private val savedState = SavedStateHandle()
    private val texts = PromptTexts(DEFAULT) { profile, access -> "${profile.name} $access" }
    private val InstructionsViewModel.editing get() = state.value as InstructionsState.Editing

    @Test
    fun `the page shows the default and the rules for this access`() {
        settings.choose(home, AssistantChoice(access = Access.SUGGEST_CHANGES))

        val expected = InstructionsState.Editing(DEFAULT, rules = "Home SUGGEST_CHANGES", isDefault = true)
        assertEquals(expected, viewModel().state.value)
    }

    @Test
    fun `an edited text belongs to the profile`() {
        val viewModel = viewModel()
        viewModel.change("$DEFAULT db-1 is the primary. ")
        viewModel.save()

        assertEquals("$DEFAULT db-1 is the primary.", settings.choiceOf(home).prompt)
        assertEquals(InstructionsState.Saved, viewModel.state.value)
    }

    @Test
    fun `the restored default is stored as no text`() {
        settings.choose(home, AssistantChoice(prompt = "Own"))
        val viewModel = viewModel()
        assertEquals("Own", viewModel.editing.text)

        viewModel.restoreDefault()

        assertEquals("Own", settings.choiceOf(home).prompt)
        assertTrue(viewModel.editing.isDefault)

        viewModel.save()

        assertNull(settings.choiceOf(home).prompt)
    }

    @Test
    fun `an empty text is not stored`() {
        val viewModel = viewModel()
        viewModel.change(" ")
        viewModel.save()

        assertEquals(" ", viewModel.editing.text)
        assertNull(settings.choiceOf(home).prompt)
    }

    @Test
    fun `a failure keeps the text`() {
        settings.error = StackError.StorageFailed
        val viewModel = viewModel()
        viewModel.change("Own")
        viewModel.save()

        assertEquals("Own", viewModel.editing.text)
        assertEquals(StackError.StorageFailed, viewModel.editing.problem)
    }

    @Test
    fun `the text comes back after Android ended the app`() {
        viewModel().change("Own")

        assertEquals("Own", viewModel().editing.text)
    }

    private fun viewModel() =
        InstructionsViewModel(
            own = FakeProfileStore(SAMPLE_PROFILE).own(),
            settings = settings,
            prompt = texts,
            savedState = savedState,
        )
}
