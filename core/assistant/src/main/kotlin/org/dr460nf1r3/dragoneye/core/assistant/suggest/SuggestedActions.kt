package org.dr460nf1r3.dragoneye.core.assistant.suggest

import org.dr460nf1r3.dragoneye.core.alerts.matchAll
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

/** The only place that writes for the assistant. Only the tap of the user leads here, and no tool can call it. */
public class SuggestedActions(
    private val services: ActionServices,
    moments: Moments,
) {
    private val silences = SilenceDesk(services.silences, moments)
    private val choices = ChoiceDesk(services)

    /** The alerts that the action has an effect on now. Null for an action without a silence. */
    internal suspend fun count(
        profile: Profile,
        action: SuggestedAction,
    ): Outcome<Int?> {
        val matchers =
            when (action) {
                is SuggestedAction.SavesSilence -> action.matchers

                is SuggestedAction.EndSilence -> action.before.matchers

                is SuggestedAction.CreateAnnotation,
                is SuggestedAction.ChangeAnnotation,
                is SuggestedAction.DeleteAnnotation,
                is SuggestedAction.Star,
                is SuggestedAction.SaveQuery,
                is SuggestedAction.ChangeNotifications,
                -> null
            } ?: return Outcome.Success(null)
        return services.silences.source.alerts(profile).then { alerts ->
            Outcome.Success(alerts.count { matchers.matchAll(it.labels) })
        }
    }

    internal suspend fun carryOut(
        profile: Profile,
        action: SuggestedAction,
        isConfirmed: Boolean,
    ): ActionResult {
        val editor = services.dashboards.editor
        val outcome =
            when (action) {
                is SuggestedAction.SavesSilence -> silences.save(profile, action, isConfirmed)
                is SuggestedAction.EndSilence -> silences.end(profile, action.before)
                is SuggestedAction.CreateAnnotation -> create(profile, action)
                is SuggestedAction.ChangeAnnotation -> change(profile, action)
                is SuggestedAction.DeleteAnnotation -> editor.delete(profile, action.id).then { withoutUndo() }
                is SuggestedAction.Star -> star(profile, action)
                is SuggestedAction.SaveQuery -> choices.saveQuery(profile, action)
                is SuggestedAction.ChangeNotifications -> choices.changeNotifications(profile, action)
            }
        return when (outcome) {
            is Outcome.Success -> outcome.value
            is Outcome.Failure -> ActionResult.Failed(outcome.error)
        }
    }

    /** Needs no unlock, because it only restores what was there before. */
    internal suspend fun takeBack(
        profile: Profile,
        undo: SuggestionUndo,
    ): Outcome<Unit> =
        when (undo) {
            is SuggestionUndo.OfSilence -> {
                silences.takeBack(profile, undo)
            }

            is SuggestionUndo.OfNewAnnotation -> {
                services.dashboards.editor.delete(profile, undo.id)
            }

            is SuggestionUndo.OfStar -> {
                services.dashboards.catalog.setStarred(profile, undo.uid, undo.isStarred)
            }

            is SuggestionUndo.OfQuery -> {
                choices.takeBack(profile, undo)
            }

            is SuggestionUndo.OfNotifications -> {
                choices.takeBack(profile, undo)
            }
        }

    private suspend fun create(
        profile: Profile,
        action: SuggestedAction.CreateAnnotation,
    ): Outcome<ActionResult> {
        val created =
            services.dashboards.editor.create(
                profile = profile,
                dashboardUid = action.dashboardUid,
                panelId = action.panelId,
                draft = action.values.toDraft(),
            )
        return created.then { Outcome.Success(ActionResult.Done(SuggestionUndo.OfNewAnnotation(it))) }
    }

    private suspend fun change(
        profile: Profile,
        action: SuggestedAction.ChangeAnnotation,
    ): Outcome<ActionResult> {
        val updated =
            services.dashboards.editor.update(
                profile = profile,
                id = action.id,
                before = action.before.toDraft(),
                after = action.after.toDraft(),
            )
        return updated.then { withoutUndo() }
    }

    private suspend fun star(
        profile: Profile,
        action: SuggestedAction.Star,
    ): Outcome<ActionResult> =
        services.dashboards.catalog.setStarred(profile, action.uid, action.isStarred).then {
            Outcome.Success(ActionResult.Done(SuggestionUndo.OfStar(action.uid, !action.isStarred)))
        }

    // The dashboard has no undo for these either.
    private fun withoutUndo() = Outcome.Success(ActionResult.Done(undo = null))
}
