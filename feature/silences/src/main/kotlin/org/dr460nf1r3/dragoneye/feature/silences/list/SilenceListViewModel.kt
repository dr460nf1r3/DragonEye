package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.current
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceActions
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceChange
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblem
import javax.inject.Inject

@HiltViewModel
internal class SilenceListViewModel
    @Inject
    constructor(
        private val own: OwnProfile,
        feed: SilenceFeed,
        private val actions: SilenceActions,
        private val drafts: SilenceDrafts,
    ) : ViewModel() {
        private val attempts = MutableStateFlow(0)
        private val notice = MutableStateFlow<SilenceNotice?>(null)
        private val question = MutableStateFlow<ExtensionQuestion?>(null)
        private var action: Job? = null

        private val contents = feed.states(requests = attempts.combine(actions.changes, ::Pair))

        val state: StateFlow<SilenceListState> =
            combine(contents, notice, question) { load, notice, question ->
                if (load is SilenceListState.Content) load.copy(notice = notice, question = question) else load
            }.stateIn(
                viewModelScope,
                KEEP_FOR_ROTATION,
                SilenceListState.Loading,
            )

        fun refresh() = attempts.update { it + 1 }

        fun extend(
            silence: Silence,
            period: SilencePeriod,
        ) = extend(silence, period, isConfirmed = false)

        fun confirm() {
            val asked = question.value ?: return
            question.value = null
            extend(asked.silence, asked.period, isConfirmed = true)
        }

        fun cancel() {
            question.value = null
        }

        fun expire(silence: Silence) =
            act { profile ->
                notice.value =
                    when (val answer = actions.expire(profile, silence)) {
                        is Outcome.Failure -> SilenceNotice.Failed(answer.error, RefusedChange.End(silence))
                        is Outcome.Success -> SilenceNotice.Ended(answer.value)
                    }
            }

        fun undo() {
            notice.value?.change?.let(::undo)
        }

        /** Sends the refused change again. */
        fun retry() {
            when (val refused = (notice.value as? SilenceNotice.Failed)?.refused) {
                is RefusedChange.Extend -> extend(refused.silence, refused.period)
                is RefusedChange.End -> expire(refused.silence)
                is RefusedChange.Undo -> undo(refused.change)
                null -> Unit
            }
        }

        fun consumeNotice() {
            notice.value = null
        }

        private fun undo(change: SilenceChange) =
            act {
                val failure = actions.undo(change) as? Outcome.Failure
                notice.value = failure?.run { SilenceNotice.Failed(error, RefusedChange.Undo(change)) }
            }

        private fun extend(
            silence: Silence,
            period: SilencePeriod,
            isConfirmed: Boolean,
        ) = act { profile ->
            val draft = drafts.extend(silence, period.duration)
            val answer =
                actions.submit(
                    profile = profile,
                    draft = draft,
                    isConfirmed = isConfirmed,
                    write = SilenceProblem.Write.EXTEND,
                )
            when (answer) {
                is Outcome.Failure -> {
                    notice.value = SilenceNotice.Failed(answer.error, RefusedChange.Extend(silence, period))
                }

                is Outcome.Success -> {
                    when (val submission = answer.value) {
                        is Submission.NeedsConfirmation -> {
                            question.value = ExtensionQuestion(silence, period, submission)
                        }

                        is Submission.Saved -> {
                            val change = SilenceChange(profile, saved = submission.id, before = silence)
                            notice.value = SilenceNotice.Extended(draft.end, change)
                        }
                    }
                }
            }
        }

        // A second tap before the answer would for example extend the silence two times.
        private fun act(block: suspend (Profile) -> Unit) {
            if (action?.isActive == true) return
            notice.value = null
            action = viewModelScope.launch { own.current()?.let { profile -> block(profile) } }
        }
    }
