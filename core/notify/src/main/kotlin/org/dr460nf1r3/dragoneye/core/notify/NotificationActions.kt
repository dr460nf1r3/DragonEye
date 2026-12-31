package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.alerts.ACTIVE_STATES
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.SilenceTarget
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.alerts.matches
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import java.time.Clock
import java.time.Instant

/** Runs an action of a notification with the same rules as the screens of the app. It does not repeat a write. */
public class NotificationActions(
    private val source: AlertSource,
    private val silences: SilenceControl,
    private val clock: Clock,
    /** The name of the user in Grafana, which is the creator of the silence. */
    private val creator: suspend (ProfileId) -> Outcome<String>,
) {
    private val control = RemoteControl(source, silences)
    private val drafts = SilenceDrafts(clock)
    private val changes = SilenceChanges(silences = silences, control = control, drafts = drafts, clock = clock)

    /** Reads the [alerts] again, because the notification can be old. */
    public suspend fun run(
        profile: Profile,
        action: NotificationAction,
        alerts: Set<Fingerprint>,
    ): ActionResult =
        when (val firing = source.alerts(profile)) {
            is Outcome.Success -> {
                val own = firing.value.filter { it.fingerprint in alerts }
                write(profile = profile, action = action, own = own, firing = firing.value)
            }

            is Outcome.Failure -> {
                ActionResult.Failed(firing.error)
            }
        }

    public suspend fun undo(
        profile: Profile,
        silence: SilenceId,
    ): ActionResult =
        when (val end = silences.expire(profile, silence)) {
            is Outcome.Success -> ActionResult.TakenBack
            is Outcome.Failure -> ActionResult.Failed(end.error)
        }

    /** Reads the [silence] again, because another person can have changed or ended it. */
    public suspend fun change(
        profile: Profile,
        silence: SilenceId,
        action: SilenceAction,
    ): ActionResult = changes.change(profile, silence, action)

    /** Takes a [change] back, so that the silence has the [end] of before. */
    public suspend fun restore(
        profile: Profile,
        silence: SilenceId,
        end: Instant,
    ): ActionResult = changes.restore(profile, silence, end)

    private suspend fun write(
        profile: Profile,
        action: NotificationAction,
        own: List<Alert>,
        firing: List<Alert>,
    ): ActionResult {
        val active = own.filter { it.state in ACTIVE_STATES }
        if (active.isEmpty()) return ActionResult.NothingToDo(own.mapTo(mutableSetOf()) { it.state })
        val target = SilenceTarget(active, firing)
        return when (val user = creator(profile.id)) {
            is Outcome.Success -> {
                draftOf(profile = profile, action = action, target = target, user = user.value)
                    ?.takeUnless { it.isTooWideFor(target) }
                    ?.let { submit(profile, it) }
                    ?: ActionResult.OpenApp
            }

            is Outcome.Failure -> {
                ActionResult.Failed(user.error)
            }
        }
    }

    private fun draftOf(
        profile: Profile,
        action: NotificationAction,
        target: SilenceTarget,
        user: String,
    ): SilenceDraft? =
        when (action) {
            NotificationAction.ACKNOWLEDGE -> {
                drafts.acknowledge(target, user, profile.silenceRules)
            }

            NotificationAction.SILENCE_ONE_HOUR -> {
                val end = clock.instant() + SilencePeriod.ONE_HOUR.duration
                drafts.silence(target = target, end = end, creator = user, comment = "Silenced with DragonEye")
            }
        }

    // A notification cannot show that the silence of its only alert would also match another one.
    private fun SilenceDraft.isTooWideFor(target: SilenceTarget): Boolean =
        target.alerts.size == 1 && target.firing.count(::matches) > 1

    private suspend fun submit(
        profile: Profile,
        draft: SilenceDraft,
    ): ActionResult =
        when (val submission = control.submit(profile, draft, isConfirmed = false)) {
            is Outcome.Success -> {
                when (val result = submission.value) {
                    is Submission.Saved -> ActionResult.Done(result.id)
                    is Submission.NeedsConfirmation -> ActionResult.OpenApp
                }
            }

            is Outcome.Failure -> {
                ActionResult.Failed(submission.error)
            }
        }
}
