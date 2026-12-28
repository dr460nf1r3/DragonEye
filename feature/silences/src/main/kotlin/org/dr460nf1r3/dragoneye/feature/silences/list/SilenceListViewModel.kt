package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceActions
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceChange
import javax.inject.Inject

@HiltViewModel
internal class SilenceListViewModel
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val sessions: Sessions,
        private val silences: SilenceControl,
        private val actions: SilenceActions,
        private val drafts: SilenceDrafts,
    ) : ViewModel() {
        private val attempts = MutableStateFlow(0)
        private val notice = MutableStateFlow<SilenceNotice?>(null)
        private val question = MutableStateFlow<ExtensionQuestion?>(null)
        private var action: Job? = null

        // A screen that comes back shows this until the server gives a new list.
        private var last: Pair<Profile, SilenceListState.Content>? = null

        val state: StateFlow<SilenceListState> =
            combine(loads(), notice, question) { load, notice, question ->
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
                        is Outcome.Failure -> SilenceNotice.Failed(answer.error)
                        is Outcome.Success -> SilenceNotice.Ended(answer.value)
                    }
            }

        fun undo() {
            val change = notice.value?.change ?: return
            act {
                notice.value =
                    (actions.undo(change) as? Outcome.Failure)?.let { failure -> SilenceNotice.Failed(failure.error) }
            }
        }

        fun consumeNotice() {
            notice.value = null
        }

        private fun extend(
            silence: Silence,
            period: SilencePeriod,
            isConfirmed: Boolean,
        ) = act { profile ->
            val draft = drafts.extend(silence, period.duration)
            when (val answer = actions.submit(profile, draft, isConfirmed)) {
                is Outcome.Failure -> {
                    notice.value = SilenceNotice.Failed(answer.error)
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
            action = viewModelScope.launch { profiles.active.first()?.let { profile -> block(profile) } }
        }

        private fun loads(): Flow<SilenceListState> =
            profiles.active.distinctUntilChanged().flatMapLatest { profile ->
                when {
                    profile == null -> {
                        flowOf(SilenceListState.NoProfile)
                    }

                    profile.alertmanagerUid == null -> {
                        flowOf(SilenceListState.NoAlertmanager)
                    }

                    else -> {
                        combine(
                            flow = sessions.state(profile.id),
                            flow2 = attempts,
                            flow3 = actions.changes,
                            transform = ::Triple,
                        ).flatMapLatest { load(profile) }
                    }
                }
            }

        private fun load(profile: Profile): Flow<SilenceListState> =
            flow {
                val before = last?.takeIf { it.first == profile }?.second
                emit(before?.copy(isRefreshing = true) ?: SilenceListState.Loading)
                when (val answer = silences.silences(profile)) {
                    is Outcome.Failure -> {
                        val isUseful = answer.error != StackError.SignedOut
                        emit(
                            before?.takeIf { isUseful }?.copy(problem = answer.error)
                                ?: SilenceListState.Failed(answer.error),
                        )
                    }

                    is Outcome.Success -> {
                        val content = SilenceListState.Content(answer.value.inSections())
                        last = profile to content
                        emit(content)
                    }
                }
            }
    }
