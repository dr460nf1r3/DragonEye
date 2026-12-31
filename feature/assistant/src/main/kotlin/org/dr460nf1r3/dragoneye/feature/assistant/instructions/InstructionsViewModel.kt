package org.dr460nf1r3.dragoneye.feature.assistant.instructions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.current
import org.dr460nf1r3.dragoneye.feature.assistant.PromptTexts
import javax.inject.Inject

private const val DRAFT = "draft"

/** The part of the prompt that the user can edit, for the active profile. */
@HiltViewModel
internal class InstructionsViewModel
    @Inject
    constructor(
        private val own: OwnProfile,
        private val settings: AssistantSettings,
        private val prompt: PromptTexts,
        private val savedState: SavedStateHandle,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow<InstructionsState>(InstructionsState.Loading)

        val state: StateFlow<InstructionsState> = mutableState.asStateFlow()

        init {
            viewModelScope.launch {
                own.current()?.let { profile ->
                    val choice = settings.choice(profile.id).first()
                    val text = savedState.get<String>(DRAFT) ?: choice.prompt ?: prompt.default
                    mutableState.value =
                        InstructionsState.Editing(
                            text = text,
                            rules = prompt.rules(profile, choice.access),
                            isDefault = isDefault(text),
                        )
                }
            }
        }

        fun change(text: String) {
            val editing = state.value as? InstructionsState.Editing ?: return
            savedState[DRAFT] = text
            mutableState.value = editing.copy(text = text, isDefault = isDefault(text), problem = null)
        }

        /** Only the field changes, so the user can still go back without saving. */
        fun restoreDefault() {
            change(prompt.default)
        }

        /** The app does not store the default, so an update can improve it. */
        fun save() {
            val editing = state.value as? InstructionsState.Editing ?: return
            if (editing.text.isBlank()) return
            val edited = editing.text.trim().takeUnless(::isDefault)
            viewModelScope.launch {
                own.current()?.let { profile ->
                    val written =
                        withContext(NonCancellable) { settings.update(profile.id) { it.copy(prompt = edited) } }
                    mutableState.value =
                        when (written) {
                            is Outcome.Failure -> editing.copy(problem = written.error)
                            is Outcome.Success -> InstructionsState.Saved
                        }
                }
            }
        }

        private fun isDefault(text: String): Boolean = text.trim() == prompt.default.trim()
    }
