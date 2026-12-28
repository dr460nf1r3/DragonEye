package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.time.Clock
import java.time.Instant

/** Changes a silence that exists for [NotificationActions]. It reads the silence again before each write. */
internal class SilenceChanges(
    private val silences: SilenceControl,
    private val control: RemoteControl,
    private val drafts: SilenceDrafts,
    private val clock: Clock,
) {
    suspend fun change(
        profile: Profile,
        id: SilenceId,
        action: SilenceAction,
    ): ActionResult =
        resultOf(profile, id) { silence ->
            when {
                silence == null || silence.isOver() -> Outcome.Success(ActionResult.SilenceOver)
                action.extension == null -> expire(profile, silence)
                else -> extend(profile, silence, action.extension)
            }
        }

    /** Needs no confirmation, because the silence covers what it covered before. */
    suspend fun restore(
        profile: Profile,
        id: SilenceId,
        end: Instant,
    ): ActionResult =
        resultOf(profile, id) { silence ->
            when {
                silence == null -> Outcome.Failure(StackError.NotFound)
                end <= clock.instant() -> silences.expire(profile, id).then { NOTHING }
                silence.isOver() -> copy(profile, silence, end)
                else -> silences.save(profile, silence.toDraft().copy(end = end)).then { TAKEN_BACK }
            }
        }

    private suspend fun resultOf(
        profile: Profile,
        id: SilenceId,
        write: suspend (Silence?) -> Outcome<ActionResult>,
    ): ActionResult {
        val result = silences.silences(profile).then { all -> write(all.find { it.id == id }) }
        return when (result) {
            is Outcome.Success -> result.value
            is Outcome.Failure -> ActionResult.Failed(result.error)
        }
    }

    private suspend fun expire(
        profile: Profile,
        silence: Silence,
    ): Outcome<ActionResult> =
        silences.expire(profile, silence.id).then { Outcome.Success(ActionResult.Ended(before = silence.end)) }

    private suspend fun extend(
        profile: Profile,
        silence: Silence,
        period: SilencePeriod,
    ): Outcome<ActionResult> {
        val draft = drafts.extend(silence, period.duration)
        return control.submit(profile, draft, isConfirmed = false).then { submission ->
            Outcome.Success(
                when (submission) {
                    is Submission.Saved -> ActionResult.Extended(end = draft.end, before = silence.end)
                    is Submission.NeedsConfirmation -> ActionResult.OpenApp
                },
            )
        }
    }

    // Alertmanager does not start an ended silence again.
    private suspend fun copy(
        profile: Profile,
        silence: Silence,
        end: Instant,
    ): Outcome<ActionResult> =
        silences.save(profile, silence.toDraft().copy(id = null, start = null, end = end)).then { NOTHING }

    private fun Silence.isOver() = state == SilenceState.EXPIRED || end <= clock.instant()

    private companion object {
        /** The notification is about a silence that is gone. A copy has another ID and gets its own one. */
        val NOTHING = Outcome.Success(ActionResult.NothingToDo())
        val TAKEN_BACK = Outcome.Success(ActionResult.TakenBack)
    }
}
