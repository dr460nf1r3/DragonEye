package org.dr460nf1r3.dragoneye.core.assistant.suggest

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.dr460nf1r3.dragoneye.core.query.log.withoutSaved

/** Writes what the phone keeps for the user, which are the saved queries and the notifications. */
internal class ChoiceDesk(
    private val services: ActionServices,
) {
    suspend fun takeBack(
        profile: Profile,
        undo: SuggestionUndo.OfQuery,
    ): Outcome<Unit> =
        services.queries.update(profile.id) { log ->
            undo.before?.let(log::withSaved) ?: log.withoutSaved(undo.name)
        }

    suspend fun saveQuery(
        profile: Profile,
        action: SuggestedAction.SaveQuery,
    ): Outcome<ActionResult> =
        services.queries.update(profile.id) { it.withSaved(action.query) }.then {
            done(SuggestionUndo.OfQuery(action.query.name, action.before))
        }

    suspend fun changeNotifications(
        profile: Profile,
        action: SuggestedAction.ChangeNotifications,
    ): Outcome<ActionResult> =
        write(profile = profile, before = action.before, after = action.after).then {
            done(SuggestionUndo.OfNotifications(before = action.before, after = action.after))
        }

    suspend fun takeBack(
        profile: Profile,
        undo: SuggestionUndo.OfNotifications,
    ): Outcome<Unit> = write(profile = profile, before = undo.after, after = undo.before)

    // Writes only what differs, so another change in the meantime stays.
    private suspend fun write(
        profile: Profile,
        before: NotificationValues,
        after: NotificationValues,
    ): Outcome<Unit> {
        val hasOther = before.receivers != after.receivers || before.matchers != after.matchers
        val stored = if (hasOther) writeProfile(profile, before, after) else Outcome.Success(Unit)
        return stored.then { writeRules(before, after) }
    }

    private suspend fun writeProfile(
        profile: Profile,
        before: NotificationValues,
        after: NotificationValues,
    ): Outcome<Unit> {
        val outcome =
            services.notifications.store.updateState(profile.id) { state ->
                state.copy(
                    receivers = if (before.receivers == after.receivers) state.receivers else after.receivers,
                    matchers = if (before.matchers == after.matchers) state.matchers else after.matchers,
                )
            }
        if (outcome is Outcome.Success && before.matchers != after.matchers) services.notifications.onMatchersChanged()
        return outcome
    }

    private suspend fun writeRules(
        before: NotificationValues,
        after: NotificationValues,
    ): Outcome<Unit> {
        val severities = after.severities.filter { (severity, rule) -> before.severities[severity] != rule }
        return if (severities.isEmpty() && before.quietHours == after.quietHours) {
            Outcome.Success(Unit)
        } else {
            services.notifications.store.updateRules { rules ->
                rules.copy(
                    severities = rules.severities + severities,
                    quietHours = if (before.quietHours == after.quietHours) rules.quietHours else after.quietHours,
                )
            }
        }
    }

    private fun done(undo: SuggestionUndo) = Outcome.Success(ActionResult.Done(undo))
}
