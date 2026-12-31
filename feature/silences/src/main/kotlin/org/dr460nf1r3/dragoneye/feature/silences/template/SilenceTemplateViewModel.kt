package org.dr460nf1r3.dragoneye.feature.silences.template

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.savedstate.SavedState
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplateStore
import org.dr460nf1r3.dragoneye.core.alerts.template.with
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.current
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceTemplateKey

private const val TEMPLATE = "template"

/** Keeps the text of the user in [savedState], because Android can end the app in the background. */
@HiltViewModel(assistedFactory = SilenceTemplateViewModel.Factory::class)
internal class SilenceTemplateViewModel
    @AssistedInject
    constructor(
        @Assisted private val key: SilenceTemplateKey,
        private val own: OwnProfile,
        private val store: SilenceTemplateStore,
        private val savedState: SavedStateHandle,
    ) : ViewModel() {
        private val mutableState =
            MutableStateFlow(SilenceTemplateState(typed() ?: key.template, isNew = key.changed == null))
        val state: StateFlow<SilenceTemplateState> = mutableState.asStateFlow()

        /** The problems only change after the first attempt to save. */
        fun change(template: SilenceTemplate) {
            savedState[TEMPLATE] = encodeToSavedState(template)
            mutableState.update { old ->
                val left = old.problems.intersect(template.problems())
                val isTaken = TemplateProblem.NAME_IN_USE in old.problems && template.name == old.template.name
                old.copy(template = template, problems = if (isTaken) left + TemplateProblem.NAME_IN_USE else left)
            }
        }

        fun save() {
            if (state.value.isSaving) return
            val template = state.value.template.withoutOuterSpaces()
            val problems = template.problems()
            mutableState.update { it.copy(problems = problems, isSaving = problems.isEmpty(), error = null) }
            if (problems.isEmpty()) viewModelScope.launch { write(template) }
        }

        // The name is checked in the change, because the store can have another template by then.
        private suspend fun write(template: SilenceTemplate) {
            var isTaken = false
            val answer =
                store.updateFor(own.current()) { all ->
                    isTaken = template.name != key.changed && all.any { it.name == template.name }
                    if (isTaken) all else all.with(template, replaced = key.changed)
                }
            mutableState.update { old ->
                when {
                    answer is Outcome.Failure -> old.copy(isSaving = false, error = answer.error)
                    isTaken -> old.copy(isSaving = false, problems = setOf(TemplateProblem.NAME_IN_USE))
                    else -> old.copy(isSaving = false, isSaved = true)
                }
            }
        }

        // A space in the value of a label has a meaning.
        private fun SilenceTemplate.withoutOuterSpaces(): SilenceTemplate {
            val matchers = matchers.map { it.copy(name = it.name.trim()) }
            return copy(name = name.trim(), matchers = matchers, comment = comment.trim())
        }

        private fun typed(): SilenceTemplate? =
            savedState.get<SavedState>(TEMPLATE)?.let { decodeFromSavedState<SilenceTemplate>(it) }

        @AssistedFactory
        fun interface Factory {
            fun create(key: SilenceTemplateKey): SilenceTemplateViewModel
        }
    }
