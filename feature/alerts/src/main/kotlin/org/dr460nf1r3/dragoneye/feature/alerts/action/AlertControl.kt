package org.dr460nf1r3.dragoneye.feature.alerts.action

import kotlinx.coroutines.flow.StateFlow
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceTarget
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.alerts.matches
import org.dr460nf1r3.dragoneye.core.alerts.restore
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.finishWrite
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState.Running
import org.dr460nf1r3.dragoneye.feature.alerts.feed.ShownAlerts
import javax.inject.Inject

/** Runs the actions of one screen and keeps what the screen shows about them. */
internal class AlertControl
    @Inject
    constructor(
        private val source: AlertSource,
        private val remote: RemoteControl,
        private val silences: SilenceControl,
        private val drafts: UserDrafts,
        private val states: ActionStates,
        private val selection: SelectionControl,
    ) {
        val state: StateFlow<ActionState> = states.state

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
                    states.hide(event.notice)
                }

                ActionEvent.Cancel -> {
                    states.cancel()
                }

                is ActionEvent.OfSelection -> {
                    selection.handle(event, shown)
                }
            }
        }

        private fun choose(
            event: ActionEvent.ChooseSilence,
            firing: List<Alert>,
        ) {
            val alerts = event.alerts
            val draft = drafts.preview(SilenceTarget(alerts, firing))
            if (draft == null) {
                states.show(ActionNotice.Refused(ActionNotice.Reason.NO_COMMON_LABEL))
            } else {
                val (missing, present) = draft.matchers.partition { it.value.isEmpty() }
                val choice =
                    SilenceChoice.Shared(
                        profile = event.profile,
                        alerts = alerts,
                        labels = present.associate { it.name to it.value },
                        leftOut = missing.map { it.name },
                        matched = firing.count(draft::matches),
                        openedAt = drafts.now,
                    )
                states.choose(choice)
            }
        }

        private suspend fun run(
            attempt: Attempt,
            isConfirmed: Boolean = false,
        ) = states.run(listOf(Running(attempt.profile.id, attempt.action))) {
            when (val end = perform(attempt, isConfirmed)) {
                is End.Ask -> states.ask(end.question)
                is End.Tell -> states.show(end.notice)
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
                    submit(attempt, drafts.draftOf(action), isConfirmed)
                }

                is AlertAction.NewSilence -> {
                    create(attempt, action, isConfirmed)
                }
            }

        // The shown alerts can be old, and a silence that was not compared with the current ones can match others.
        private suspend fun create(
            attempt: Attempt,
            action: AlertAction.NewSilence,
            isConfirmed: Boolean,
        ): End {
            val profile = attempt.profile
            val end =
                drafts.userOf(profile).then { user ->
                    source.alerts(profile).then { firing ->
                        val target = SilenceTarget(action.alerts, firing)
                        val draft = drafts.draftOf(action = action, target = target, profile = profile, user = user)
                        Outcome.Success(submit(attempt.copy(firing = firing), draft, isConfirmed))
                    }
                }
            return when (end) {
                is Outcome.Success -> end.value
                is Outcome.Failure -> End.Tell(ActionNotice.Failed(attempt, end.error))
            }
        }

        private suspend fun submit(
            attempt: Attempt,
            draft: SilenceDraft?,
            isConfirmed: Boolean,
        ): End =
            if (draft == null) {
                End.Tell(ActionNotice.Refused(ActionNotice.Reason.NO_COMMON_LABEL))
            } else if (drafts.isLate(draft)) {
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
                    End.Ask(ActionState.Question(ActionEvent.Confirm(attempt), this))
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
                is ActionNotice.DoneEach -> selection.takeBack(notice.placed.map { it.silence })
                is ActionNotice.UndoEachFailed -> selection.takeBack(notice.left)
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
                    states.show(ActionNotice.UndoFailed(profile, undo, answer.error))
                }

                is Outcome.Success -> {
                    states.show(ActionNotice.Undone)
                }
            }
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
