package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.core.model.then

/**
 * The way to save each silence. It asks before a silence hides more alerts than the operator possibly expects.
 * Without a [guard] no confirmation counts, so it never saves such a silence.
 */
public class RemoteControl(
    private val source: AlertSource,
    private val silences: SilenceControl,
    private val guard: ConfirmationGuard? = null,
) {
    /** A silence of more alerts than the [limit] needs a confirmation that the [guard] accepts. */
    public suspend fun submit(
        profile: Profile,
        draft: SilenceDraft,
        isConfirmed: Boolean,
        limit: Int = CONFIRMATION_LIMIT,
    ): Outcome<Submission> =
        source.alerts(profile).then { alerts ->
            val matched = alerts.count(draft::matches)
            when {
                matched <= limit -> save(profile, draft)
                isConfirmed -> saveIfAccepted(profile, draft, matched)
                else -> Outcome.Success(Submission.NeedsConfirmation(matched))
            }
        }

    private suspend fun saveIfAccepted(
        profile: Profile,
        draft: SilenceDraft,
        matched: Int,
    ): Outcome<Submission> =
        when (val answer = guard?.check() ?: UnlockResult.NoPrompt) {
            UnlockResult.Unlocked -> save(profile, draft)
            is UnlockResult.Refused -> Outcome.Success(Submission.NeedsConfirmation(matched, answer))
        }

    private suspend fun save(
        profile: Profile,
        draft: SilenceDraft,
    ): Outcome<Submission> = silences.save(profile, draft).then { Outcome.Success(Submission.Saved(it)) }

    public companion object {
        public const val CONFIRMATION_LIMIT: Int = 10
    }
}
