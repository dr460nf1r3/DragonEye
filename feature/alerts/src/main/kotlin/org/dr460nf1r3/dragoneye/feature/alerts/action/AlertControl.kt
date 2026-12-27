package org.dr460nf1r3.dragoneye.feature.alerts.action

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.alerts.SilenceProblem
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.alerts.matches
import org.dr460nf1r3.dragoneye.core.alerts.problemsAt
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.userName
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.feed.SilenceChanges
import java.time.Clock
import javax.inject.Inject

/** Runs the actions of one screen and keeps what the screen shows about them. */
internal class AlertControl
    @Inject
    constructor(
        private val sessions: Sessions,
        private val remote: RemoteControl,
        private val silences: SilenceControl,
        private val drafts: SilenceDrafts,
        private val changes: SilenceChanges,
        private val clock: Clock,
    ) {
        private val states = MutableStateFlow(ActionState())

        val state: StateFlow<ActionState> = states.asStateFlow()

        /** An action is for the alerts of the [feed] that the user saw. */
        suspend fun handle(
            event: ActionEvent,
            feed: AlertFeed,
        ) {
            when (event) {
                is ActionEvent.Start -> feed.loaded?.let { run(Attempt(it.profile, it.alerts, event.action)) }
                is ActionEvent.ChooseSilence -> feed.loaded?.let { choose(alerts = event.alerts, firing = it.alerts) }
                is ActionEvent.Confirm -> run(event.attempt, isConfirmed = true)
                is ActionEvent.Retry -> run(event.attempt)
                is ActionEvent.TakeBack -> takeBack(event.notice)
                is ActionEvent.Shown -> states.update { if (it.notice == event.notice) it.copy(notice = null) else it }
                ActionEvent.Cancel -> states.update { it.copy(question = null, choice = null) }
            }
        }

        private fun choose(
            alerts: List<Alert>,
            firing: List<Alert>,
        ) {
            val now = clock.instant()
            val draft = drafts.silence(alerts = alerts, end = now, creator = "", comment = "")
            if (draft == null) {
                show(ActionNotice.Refused(ActionNotice.Reason.NO_COMMON_LABEL))
            } else {
                val choice =
                    SilenceChoice(
                        alerts = alerts,
                        labels = draft.matchers.associate { it.name to it.value },
                        matched = firing.count(draft::matches),
                        openedAt = now,
                    )
                states.update { it.copy(choice = choice) }
            }
        }

        // The write continues if the user leaves the screen, because the user already gave the order.
        private suspend fun run(
            attempt: Attempt,
            isConfirmed: Boolean = false,
        ) {
            val action = attempt.action
            if (!states.value.isRunning(action)) {
                states.update { it.copy(running = it.running + action, question = null, choice = null, notice = null) }
                withContext(NonCancellable) {
                    when (val end = perform(attempt, isConfirmed)) {
                        is End.Ask -> states.update { it.copy(question = end.question) }
                        is End.Tell -> show(end.notice)
                    }
                }
                states.update { it.copy(running = it.running - action) }
            }
        }

        private suspend fun perform(
            attempt: Attempt,
            isConfirmed: Boolean,
        ): End =
            when (val action = attempt.action) {
                is AlertAction.EndSilence -> {
                    val undo = Undo.Restore(action.silence.toDraft().copy(id = null, start = null))
                    val firing = attempt.firing.count(undo.draft::matches)
                    when (val answer = silences.expire(attempt.profile, action.silence.id)) {
                        is Outcome.Success -> done(attempt, firing, undo)
                        is Outcome.Failure -> failed(attempt, answer.error)
                    }
                }

                is AlertAction.Extend -> {
                    submit(attempt, drafts.extend(action.silence, action.period.duration), isConfirmed)
                }

                is AlertAction.Acknowledge -> {
                    asUser(attempt) { user -> submit(attempt, drafts.acknowledge(action.alerts, user), isConfirmed) }
                }

                is AlertAction.SilenceAlerts -> {
                    asUser(attempt) { user ->
                        val end = action.end.from(clock.instant())
                        val draft =
                            drafts.silence(
                                alerts = action.alerts,
                                end = end,
                                creator = user,
                                comment = action.comment,
                            )
                        submit(attempt, draft, isConfirmed)
                    }
                }
            }

        private suspend fun asUser(
            attempt: Attempt,
            next: suspend (String) -> End,
        ): End =
            when (val user = sessions.userName(attempt.profile.id)) {
                is Outcome.Success -> next(user.value)
                is Outcome.Failure -> failed(attempt, user.error)
            }

        private suspend fun submit(
            attempt: Attempt,
            draft: SilenceDraft?,
            isConfirmed: Boolean,
        ): End =
            if (draft == null) {
                End.Tell(ActionNotice.Refused(ActionNotice.Reason.NO_COMMON_LABEL))
            } else if (SilenceProblem.ENDS_TOO_EARLY in draft.problemsAt(clock.instant())) {
                End.Tell(ActionNotice.Refused(ActionNotice.Reason.ENDS_TOO_EARLY))
            } else {
                when (val answer = remote.submit(attempt.profile, draft, isConfirmed)) {
                    is Outcome.Failure -> failed(attempt, answer.error)
                    is Outcome.Success -> answer.value.toEnd(attempt, draft)
                }
            }

        private fun Submission.toEnd(
            attempt: Attempt,
            draft: SilenceDraft,
        ): End =
            when (this) {
                is Submission.NeedsConfirmation -> {
                    End.Ask(ActionState.Question(attempt, this))
                }

                is Submission.Saved -> {
                    val before = (attempt.action as? AlertAction.Extend)?.run { silence.toDraft() }
                    val undo = before.takeIf { draft.id != null }?.let(Undo::Restore) ?: Undo.Expire(id)
                    done(
                        attempt = attempt,
                        alerts = attempt.firing.count(draft::matches),
                        undo = undo,
                        draft = draft,
                    )
                }
            }

        private fun done(
            attempt: Attempt,
            alerts: Int,
            undo: Undo,
            draft: SilenceDraft? = null,
        ): End {
            changes.add()
            return End.Tell(ActionNotice.Done(attempt = attempt, alerts = alerts, end = draft?.end, undo = undo))
        }

        private fun failed(
            attempt: Attempt,
            error: StackError,
        ): End {
            showStateAfter(error)
            return End.Tell(ActionNotice.Failed(attempt, error))
        }

        /** Without an answer, only the lists of the server can tell what the write did. */
        private fun showStateAfter(error: StackError) {
            if (error == StackError.AnswerLost) changes.add()
        }

        private suspend fun takeBack(notice: ActionNotice) {
            when (notice) {
                is ActionNotice.Done -> takeBack(notice.attempt.profile, notice.undo)
                is ActionNotice.UndoFailed -> takeBack(notice.profile, notice.undo)
                is ActionNotice.Failed, is ActionNotice.Refused, ActionNotice.Undone -> Unit
            }
        }

        private suspend fun takeBack(
            profile: Profile,
            undo: Undo,
        ) = withContext(NonCancellable) {
            val answer =
                when (undo) {
                    is Undo.Expire -> silences.expire(profile, undo.id)
                    is Undo.Restore -> silences.save(profile, undo.draft)
                }
            when (answer) {
                is Outcome.Failure -> {
                    showStateAfter(answer.error)
                    show(ActionNotice.UndoFailed(profile, undo, answer.error))
                }

                is Outcome.Success -> {
                    changes.add()
                    show(ActionNotice.Undone)
                }
            }
        }

        private fun show(notice: ActionNotice) {
            states.update { it.copy(notice = notice, count = it.count + 1) }
        }

        private sealed interface End {
            data class Ask(
                val question: ActionState.Question,
            ) : End

            data class Tell(
                val notice: ActionNotice,
            ) : End
        }
    }
