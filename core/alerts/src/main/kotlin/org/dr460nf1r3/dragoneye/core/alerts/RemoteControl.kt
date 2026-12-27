package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

/** The way to save each silence. It asks before a silence hides more alerts than the operator possibly expects. */
public class RemoteControl(
    private val source: AlertSource,
    private val silences: SilenceControl,
) {
    /** With [isConfirmed] it does not count the alerts. */
    public suspend fun submit(
        profile: Profile,
        draft: SilenceDraft,
        isConfirmed: Boolean,
        limit: Int = CONFIRMATION_LIMIT,
    ): Outcome<Submission> =
        if (isConfirmed) {
            save(profile, draft)
        } else {
            source.alerts(profile).then { alerts ->
                val matched = alerts.count(draft::matches)
                if (matched > limit) {
                    Outcome.Success(Submission.NeedsConfirmation(matched))
                } else {
                    save(profile, draft)
                }
            }
        }

    private suspend fun save(
        profile: Profile,
        draft: SilenceDraft,
    ): Outcome<Submission> = silences.save(profile, draft).then { Outcome.Success(Submission.Saved(it)) }

    public companion object {
        public const val CONFIRMATION_LIMIT: Int = 10
    }
}
