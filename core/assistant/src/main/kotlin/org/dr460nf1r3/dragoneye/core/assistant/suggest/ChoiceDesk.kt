package org.dr460nf1r3.dragoneye.core.assistant.suggest

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.dr460nf1r3.dragoneye.core.query.log.withoutSaved
import java.util.concurrent.atomic.AtomicBoolean

/** Writes what the phone keeps for the user, which are the saved queries and the notifications. */
internal class ChoiceDesk(
    private val services: ActionServices,
) {
    suspend fun takeBack(
        profile: Profile,
        undo: SuggestionUndo.OfQuery,
    ): Outcome<Unit> =
        services.queries.update(profile.id) { log ->
            val isUnchanged = log.named(undo.saved.name) == undo.saved
            if (isUnchanged) undo.before?.let(log::withSaved) ?: log.withoutSaved(undo.saved.name) else log
        }

    suspend fun saveQuery(
        profile: Profile,
        action: SuggestedAction.SaveQuery,
    ): Outcome<ActionResult> {
        val isCurrent = AtomicBoolean()
        val written =
            services.queries.update(profile.id) { log ->
                isCurrent.set(log.isCurrentFor(action))
                if (isCurrent.get()) log.withSaved(action.query) else log
            }
        return written.then {
            if (isCurrent.get()) {
                done(SuggestionUndo.OfQuery(saved = action.query, before = action.before))
            } else {
                Outcome.Success(ActionResult.Outdated)
            }
        }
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
    ): Outcome<Unit> {
        val now = services.notifications.store.valuesOf(profile.id)
        return write(profile = profile, before = now, after = now.without(undo))
    }

    // A value that is not the written one any more is a later choice of the user.
    private fun NotificationValues.without(undo: SuggestionUndo.OfNotifications): NotificationValues {
        val (before, written) = undo
        return NotificationValues(
            receivers = if (receivers == written.receivers) before.receivers else receivers,
            matchers = if (matchers == written.matchers) before.matchers else matchers,
            severities =
                severities.mapValues { (severity, rule) ->
                    before.severities[severity]?.takeIf { rule == written.severities[severity] } ?: rule
                },
            quietHours = if (quietHours == written.quietHours) before.quietHours else quietHours,
        )
    }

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
