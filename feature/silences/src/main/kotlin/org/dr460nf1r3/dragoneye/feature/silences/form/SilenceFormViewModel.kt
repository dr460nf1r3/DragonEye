package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.alerts.problemsAt
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceActions
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceChange
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import java.time.Clock

@HiltViewModel(assistedFactory = SilenceFormViewModel.Factory::class)
internal class SilenceFormViewModel
    @AssistedInject
    constructor(
        @Assisted private val key: SilenceFormKey,
        private val profiles: ProfileStore,
        private val loader: SilenceFormLoader,
        private val actions: SilenceActions,
        private val clock: Clock,
        savedState: SavedStateHandle,
    ) : ViewModel() {
        private val editor = SilenceFormEditor(savedState)
        private val attempts = MutableStateFlow(0)

        val state: StateFlow<SilenceFormState> = editor.state.asStateFlow()

        init {
            viewModelScope.launch {
                val profile = profiles.active.filterNotNull().first()
                combine(loader.session(profile), attempts, ::Pair).collectLatest {
                    if (editor.start == null) open(profile)
                    if (editor.start != null && editor.alerts !is Outcome.Success) {
                        editor.alerts = null
                        editor.alerts = loader.alerts(profile)
                    }
                }
            }
        }

        /** Loads what did not load before: the form or the alerts for the count. */
        fun retry() = attempts.update { it + 1 }

        fun change(form: SilenceForm) = editor.change(form, clock.instant())

        /** The silence then ends this long after now. */
        fun endAfter(period: SilencePeriod) {
            val editing = state.value as? SilenceFormState.Editing ?: return
            change(editing.form.copy(end = clock.instant() + period.duration))
        }

        fun save() = save(isConfirmed = false)

        fun confirm() = save(isConfirmed = true)

        fun cancel() = editor.edit { it.copy(question = null) }

        fun undo() {
            val saved = state.value as? SilenceFormState.Saved
            if (saved == null || saved.isUndoing) return
            editor.state.value = saved.copy(isUndoing = true, error = null)
            viewModelScope.launch {
                editor.state.value =
                    when (val answer = actions.undo(saved.change)) {
                        is Outcome.Failure -> saved.copy(error = answer.error)
                        is Outcome.Success -> SilenceFormState.Undone
                    }
            }
        }

        private suspend fun open(profile: Profile) {
            editor.state.value = SilenceFormState.Loading
            when (val answer = loader.start(profile, key)) {
                is Outcome.Failure -> {
                    editor.state.value = SilenceFormState.Failed(answer.error)
                }

                is Outcome.Success -> {
                    answer.value?.let(editor::open)
                        ?: run { editor.state.value = SilenceFormState.Gone }
                }
            }
        }

        private fun save(isConfirmed: Boolean) {
            val editing = state.value as? SilenceFormState.Editing
            val start = editor.start
            if (editing == null || start == null || editing.isSaving) return
            val draft = editing.form.toDraft(start.draft)
            val problems = draft.problemsAt(clock.instant())
            val isValid = problems.isEmpty()
            editor.edit { it.copy(problems = problems, question = null, isSaving = isValid, error = null) }
            if (isValid) viewModelScope.launch { submit(draft, start, isConfirmed) }
        }

        private suspend fun submit(
            draft: SilenceDraft,
            start: SilenceFormStart,
            isConfirmed: Boolean,
        ) {
            when (val answer = actions.submit(start.profile, draft, isConfirmed)) {
                is Outcome.Failure -> {
                    editor.edit { it.copy(isSaving = false, error = answer.error) }
                }

                is Outcome.Success -> {
                    when (val submission = answer.value) {
                        is Submission.NeedsConfirmation -> {
                            editor.edit { it.copy(isSaving = false, question = submission.alerts) }
                        }

                        is Submission.Saved -> {
                            val change = SilenceChange(start.profile, saved = submission.id, before = start.before)
                            editor.finish(draft.end, change)
                        }
                    }
                }
            }
        }

        @AssistedFactory
        fun interface Factory {
            fun create(key: SilenceFormKey): SilenceFormViewModel
        }
    }
