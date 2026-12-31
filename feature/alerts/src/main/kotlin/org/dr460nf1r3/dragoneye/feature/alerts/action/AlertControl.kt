package org.dr460nf1r3.dragoneye.feature.alerts.action

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.alerts.SilenceProblem
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.alerts.matches
import org.dr460nf1r3.dragoneye.core.alerts.problemsAt
import org.dr460nf1r3.dragoneye.core.alerts.restore
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.userName
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.finishWrite
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState.Running
import org.dr460nf1r3.dragoneye.feature.alerts.feed.ShownAlerts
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

        /** An action is for what the user saw of the [shown] alerts. */
        suspend fun handle(
            event: ActionEvent,
            shown: ShownAlerts,
        ) {
            if (!shown.permits(event)) return
            when (event) {
                is ActionEvent.Start -> {
                    shown.alertsOf(event.profile)?.let {
                        run(Attempt(it.profile, it.alerts, event.action))
                    }
                }

                is ActionEvent.ChooseSilence -> {
                    shown.alertsOf(event.profile)?.let { choose(event, firing = it.alerts) }
                }

                is ActionEvent.Confirm -> {
                    run(event.attempt, isConfirmed = true)
                }

                is ActionEvent.Retry -> {
                    run(event.attempt)
                }

                is ActionEvent.TakeBack -> {
                    takeBack(event.notice)
                }

                is ActionEvent.Shown -> {
                    states.update { if (it.notice == event.notice) it.copy(notice = null) else it }
                }

                ActionEvent.Cancel -> {
                    states.update { it.copy(question = null, choice = null) }
                }
            }
        }

        private fun choose(
            event: ActionEvent.ChooseSilence,
            firing: List<Alert>,
        ) {
            val now = clock.instant()
            val alerts = event.alerts
            val draft = drafts.silence(alerts = alerts, end = now, creator = "", comment = "")
            if (draft == null) {
                show(ActionNotice.Refused(ActionNotice.Reason.NO_COMMON_LABEL))
            } else {
                val choice =
                    SilenceChoice(
                        profile = event.profile,
                        alerts = alerts,
                        labels = draft.matchers.associate { it.name to it.value },
                        matched = firing.count(draft::matches),
                        openedAt = now,
                    )
                states.update { it.copy(choice = choice) }
            }
        }

        private suspend fun run(
            attempt: Attempt,
            isConfirmed: Boolean = false,
        ) {
            val action = attempt.action
            val run = Running(attempt.profile.id, action)
            if (!states.value.isRunning(run)) {
                states.update { it.copy(running = it.running + run, question = null, choice = null, notice = null) }
                finishWrite {
                    when (val end = perform(attempt, isConfirmed)) {
                        is End.Ask -> states.update { it.copy(question = end.question) }
                        is End.Tell -> show(end.notice)
                    }
                }
                states.update { it.copy(running = it.running - run) }
            }
        }

        private suspend fun perform(
            attempt: Attempt,
            isConfirmed: Boolean,
        ): End =
            when (val action = attempt.action) {
                is AlertAction.EndSilence -> {
                    val undo = Undo.Restore(action.silence)
                    val firing = attempt.firing.count(action.silence.toDraft()::matches)
                    when (val answer = silences.expire(attempt.profile, action.silence.id)) {
                        is Outcome.Success -> done(attempt, firing, undo)
                        is Outcome.Failure -> End.Tell(ActionNotice.Failed(attempt, answer.error))
                    }
                }

                is AlertAction.Extend -> {
                    submit(attempt, drafts.extend(action.silence, action.period.duration), isConfirmed)
                }

                is AlertAction.Acknowledge -> {
                    asUser(attempt) { user ->
                        val draft = drafts.acknowledge(action.alerts, user, attempt.profile.silenceRules)
                        submit(attempt, draft, isConfirmed)
                    }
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
                is Outcome.Failure -> End.Tell(ActionNotice.Failed(attempt, user.error))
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
                    is Outcome.Failure -> End.Tell(ActionNotice.Failed(attempt, answer.error))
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
                    val before = (attempt.action as? AlertAction.Extend)?.silence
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
        ): End = End.Tell(ActionNotice.Done(attempt = attempt, alerts = alerts, end = draft?.end, undo = undo))

        private suspend fun takeBack(notice: ActionNotice) {
            when (notice) {
                is ActionNotice.Done -> takeBack(notice.attempt.profile, notice.undo)
                is ActionNotice.UndoFailed -> takeBack(notice.from, notice.undo)
                is ActionNotice.Failed, is ActionNotice.Refused, ActionNotice.Undone -> Unit
            }
        }

        private suspend fun takeBack(
            profile: Profile,
            undo: Undo,
        ) = finishWrite {
            val answer =
                when (undo) {
                    is Undo.Expire -> silences.expire(profile, undo.id)
                    is Undo.Restore -> silences.restore(profile, undo.silence)
                }
            when (answer) {
                is Outcome.Failure -> {
                    show(ActionNotice.UndoFailed(profile, undo, answer.error))
                }

                is Outcome.Success -> {
                    show(ActionNotice.Undone)
                }
            }
        }

        private fun show(notice: ActionNotice) {
            if (notice.isChangePossible) changes.add()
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
