package org.dr460nf1r3.dragoneye.core.assistant.suggest

import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.alerts.takeBack
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

/** Carries out the actions on silences. */
internal class SilenceDesk(
    private val services: ActionServices.Silences,
    private val moments: Moments,
) {
    suspend fun save(
        profile: Profile,
        action: SuggestedAction.SavesSilence,
        isConfirmed: Boolean,
    ): Outcome<ActionResult> {
        val before =
            when (action) {
                is SuggestedAction.ChangeSilence -> action.before
                is SuggestedAction.ExtendSilence -> action.before
                is SuggestedAction.Acknowledge, is SuggestedAction.CreateSilence -> null
            }
        return isCurrent(profile, before).then { isCurrent ->
            if (isCurrent) {
                submit(profile = profile, action = action, before = before, isConfirmed = isConfirmed)
            } else {
                OUTDATED
            }
        }
    }

    suspend fun end(
        profile: Profile,
        silence: Silence,
    ): Outcome<ActionResult> =
        isCurrent(profile, silence).then { isCurrent ->
            if (isCurrent) {
                services.control.expire(profile, silence.id).then { done(saved = null, before = silence) }
            } else {
                OUTDATED
            }
        }

    suspend fun takeBack(
        profile: Profile,
        undo: SuggestionUndo.OfSilence,
    ): Outcome<Unit> =
        services.control.takeBack(profile = profile, saved = undo.saved, before = undo.before, now = moments.now())

    private suspend fun submit(
        profile: Profile,
        action: SuggestedAction.SavesSilence,
        before: Silence?,
        isConfirmed: Boolean,
    ): Outcome<ActionResult> =
        services.creator(profile.id).then { creator ->
            val draft = action.toDraft(creator, moments.now())
            services.remote.submit(profile, draft, isConfirmed).then { submission ->
                when (submission) {
                    is Submission.Saved -> {
                        done(submission.id, before)
                    }

                    is Submission.NeedsConfirmation -> {
                        Outcome.Success(ActionResult.NeedsConfirmation(submission.alerts, submission.refusal))
                    }
                }
            }
        }

    // The user confirmed what the card shows, and another person can change the silence in the meantime.
    private suspend fun isCurrent(
        profile: Profile,
        silence: Silence?,
    ): Outcome<Boolean> {
        if (silence == null) return Outcome.Success(true)
        return services.control.silences(profile).then { all ->
            val now = all.find { it.id == silence.id }
            val isAlive = now != null && now.state != SilenceState.EXPIRED && now.end > moments.now()
            Outcome.Success(isAlive && now.copy(state = silence.state) == silence)
        }
    }

    private fun done(
        saved: SilenceId?,
        before: Silence?,
    ) = Outcome.Success(ActionResult.Done(SuggestionUndo.OfSilence(saved, before)))

    private companion object {
        val OUTDATED = Outcome.Success(ActionResult.Outdated)
    }
}
