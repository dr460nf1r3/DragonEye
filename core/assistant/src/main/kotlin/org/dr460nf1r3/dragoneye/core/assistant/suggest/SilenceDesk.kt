package org.dr460nf1r3.dragoneye.core.assistant.suggest

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.alerts.matchAll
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
    private val SuggestedAction.SavesSilence.replaced: Silence?
        get() =
            when (this) {
                is SuggestedAction.ChangeSilence -> before
                is SuggestedAction.ExtendSilence -> before
                is SuggestedAction.Acknowledge, is SuggestedAction.CreateSilence -> null
            }

    suspend fun count(
        profile: Profile,
        matchers: List<LabelMatcher>,
    ): Outcome<Int> =
        services.source.alerts(profile).then { alerts ->
            Outcome.Success(alerts.count { matchers.matchAll(it.labels) })
        }

    /**
     * Saves nothing if it would silence more alerts than the [shown] ones, which the card says. The question for many
     * alerts has the new number too, so the card does not ask before it.
     */
    suspend fun save(
        profile: Profile,
        action: SuggestedAction.SavesSilence,
        shown: Int,
        isConfirmed: Boolean,
    ): Outcome<ActionResult> =
        count(profile, action.matchers).then { alerts ->
            when {
                alerts <= shown -> {
                    submit(profile = profile, action = action, isConfirmed = isConfirmed)
                }

                alerts > profile.silenceRules.confirmationLimit -> {
                    Outcome.Success(ActionResult.NeedsConfirmation(alerts, refusal = null))
                }

                else -> {
                    Outcome.Success(ActionResult.Renewed(alerts))
                }
            }
        }

    suspend fun end(
        profile: Profile,
        silence: Silence,
    ): Outcome<ActionResult> =
        services.control
            .expire(profile, silence.id)
            .also(services.changes::add)
            .then { done(saved = null, before = silence) }

    suspend fun takeBack(
        profile: Profile,
        undo: SuggestionUndo.OfSilence,
    ): Outcome<Unit> =
        services.control
            .takeBack(profile = profile, saved = undo.saved, before = undo.before, now = moments.now())
            .also(services.changes::add)

    private suspend fun submit(
        profile: Profile,
        action: SuggestedAction.SavesSilence,
        isConfirmed: Boolean,
    ): Outcome<ActionResult> =
        services.creator(profile.id).then { creator ->
            val draft = action.toDraft(creator, moments.now())
            services.remote.submit(profile, draft, isConfirmed).also(services.changes::add).then { submission ->
                when (submission) {
                    is Submission.Saved -> {
                        done(submission.id, action.replaced)
                    }

                    is Submission.NeedsConfirmation -> {
                        Outcome.Success(ActionResult.NeedsConfirmation(submission.alerts, submission.refusal))
                    }
                }
            }
        }

    private fun done(
        saved: SilenceId?,
        before: Silence?,
    ) = Outcome.Success(ActionResult.Done(SuggestionUndo.OfSilence(saved, before)))
}
