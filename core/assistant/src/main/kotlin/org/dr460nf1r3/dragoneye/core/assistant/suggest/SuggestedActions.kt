package org.dr460nf1r3.dragoneye.core.assistant.suggest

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
    private val later = LaterChanges(services, moments)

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
        return silences.count(profile, matchers)
    }

    /** Reads again what the action is about. It writes nothing. */
    internal suspend fun check(
        profile: Profile,
        action: SuggestedAction,
    ): ActionResult =
        ifCurrent(profile, action) { count(profile, action).then { Outcome.Success(ActionResult.Renewed(it)) } }

    /** Writes only if the card still says what happens. With [isConfirmed], the user also confirmed many alerts. */
    internal suspend fun carryOut(
        profile: Profile,
        suggestion: Suggestion,
        isConfirmed: Boolean,
    ): ActionResult {
        val action = suggestion.action
        val editor = services.dashboards.editor
        return ifCurrent(profile, action) {
            when (action) {
                is SuggestedAction.SavesSilence -> {
                    silences.save(
                        profile = profile,
                        action = action,
                        shown = suggestion.alerts ?: 0,
                        isConfirmed = isConfirmed,
                    )
                }

                is SuggestedAction.EndSilence -> {
                    silences.end(profile, action.before)
                }

                is SuggestedAction.CreateAnnotation -> {
                    create(profile, action)
                }

                is SuggestedAction.ChangeAnnotation -> {
                    change(profile, action)
                }

                is SuggestedAction.DeleteAnnotation -> {
                    editor.delete(profile, action.id).then { withoutUndo() }
                }

                is SuggestedAction.Star -> {
                    star(profile, action)
                }

                is SuggestedAction.SaveQuery -> {
                    choices.saveQuery(profile, action)
                }

                is SuggestedAction.ChangeNotifications -> {
                    choices.changeNotifications(profile, action)
                }
            }
        }
    }

    private suspend fun ifCurrent(
        profile: Profile,
        action: SuggestedAction,
        work: suspend () -> Outcome<ActionResult>,
    ): ActionResult {
        val outcome =
            later.isCurrent(profile, action).then { isCurrent ->
                if (isCurrent) work() else Outcome.Success(ActionResult.Outdated)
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
                draft = action.values,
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
                before = action.before,
                after = action.after,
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
