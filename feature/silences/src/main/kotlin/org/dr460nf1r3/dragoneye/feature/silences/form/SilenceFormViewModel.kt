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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.current
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceActions
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceChange
import org.dr460nf1r3.dragoneye.feature.silences.component.minutes
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblem
import java.time.Clock

@HiltViewModel(assistedFactory = SilenceFormViewModel.Factory::class)
internal class SilenceFormViewModel
    @AssistedInject
    constructor(
        @Assisted private val key: SilenceFormKey,
        private val own: OwnProfile,
        private val loader: SilenceFormLoader,
        private val actions: SilenceActions,
        private val clock: Clock,
        savedState: SavedStateHandle,
    ) : ViewModel() {
        private val editor = SilenceFormEditor(savedState)
        private val attempts = MutableStateFlow(0)

        val state: StateFlow<SilenceFormState> = editor.state

        /** What is in the form now. Null if it is not open. */
        val template: SilenceTemplate? get() = editor.template(clock.instant())

        init {
            viewModelScope.launch {
                own.profile.collectLatest { profile ->
                    if (profile != null) {
                        combine(loader.session(profile), attempts, ::Pair).collectLatest {
                            if (editor.start == null) open(profile)
                            if (editor.start != null && editor.alerts !is Outcome.Success) {
                                editor.alerts = null
                                editor.alerts = loader.alerts(profile)
                            }
                        }
                    }
                }
            }
        }

        /** Loads what did not load before: the form or the alerts for the count. */
        fun retry() = attempts.update { it + 1 }

        fun change(form: SilenceForm) = editor.change(form, clock.instant())

        /** The silence then ends this long after its start. */
        fun endAfter(period: SilencePeriod) {
            val editing = state.value as? SilenceFormState.Editing ?: return
            change(editing.form.copy(minutes = period.minutes))
        }

        fun save() = save(isConfirmed = false)

        fun confirm() = save(isConfirmed = true)

        fun cancel() = editor.edit { it.copy(question = null) }

        fun undo() {
            val saved = state.value as? SilenceFormState.Saved
            if (saved == null || !saved.isUndoPossible) return
            editor.show(saved.copy(isUndoing = true, error = null))
            viewModelScope.launch { undo(saved) }
        }

        private suspend fun open(profile: Profile) {
            editor.show(SilenceFormState.Loading)
            when (val answer = loader.start(profile, key)) {
                is Outcome.Failure -> {
                    editor.show(SilenceFormState.Failed(answer.error))
                }

                is Outcome.Success -> {
                    answer.value?.let { editor.open(it, clock.instant()) } ?: editor.show(SilenceFormState.Gone)
                }
            }
        }

        private fun save(isConfirmed: Boolean) {
            val editing = state.value as? SilenceFormState.Editing
            val start = editor.start
            if (editing == null || start == null || editing.isSaving) return
            val now = clock.instant()
            val form = editing.form.countedFrom(now)
            val problems = start.problemsOf(form, now)
            val isValid = problems.isEmpty()
            editor.edit { it.copy(form = form, problems = problems, question = null, isSaving = isValid, error = null) }
            if (isValid) viewModelScope.launch { submit(form, start, isConfirmed) }
        }

        // The profile of the form can have another user by now.
        private suspend fun undo(saved: SilenceFormState.Saved) {
            if (own.current() == null) return
            editor.show(
                when (val answer = actions.undo(saved.change)) {
                    is Outcome.Failure -> saved.copy(error = answer.error)
                    is Outcome.Success -> SilenceFormState.Undone
                },
            )
        }

        private suspend fun submit(
            form: SilenceForm,
            start: SilenceFormStart,
            isConfirmed: Boolean,
        ) {
            if (own.current() == null) return
            val answer =
                actions.submit(
                    profile = start.profile,
                    draft = form.toDraft(start),
                    isConfirmed = isConfirmed,
                    write = SilenceProblem.Write.SAVE,
                )
            when (answer) {
                is Outcome.Failure -> {
                    editor.edit { it.copy(isSaving = false, error = answer.error) }
                }

                is Outcome.Success -> {
                    when (val submission = answer.value) {
                        is Submission.NeedsConfirmation -> {
                            editor.edit { it.copy(isSaving = false, question = submission) }
                        }

                        is Submission.Saved -> {
                            val change = SilenceChange(start.profile, saved = submission.id, before = start.before)
                            editor.finish(form, change)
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
