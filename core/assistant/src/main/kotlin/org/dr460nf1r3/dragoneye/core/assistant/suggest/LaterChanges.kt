package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog

/**
 * Compares what the card shows with the stack and the phone of now. The user confirmed what the card shows, and
 * somebody can change it in the meantime.
 */
internal class LaterChanges(
    private val services: ActionServices,
    private val moments: Moments,
) {
    /** True if the [action] still means what the card says. */
    suspend fun isCurrent(
        profile: Profile,
        action: SuggestedAction,
    ): Outcome<Boolean> =
        when (action) {
            is SuggestedAction.Acknowledge, is SuggestedAction.CreateSilence -> {
                Outcome.Success(true)
            }

            is SuggestedAction.ChangeSilence -> {
                isSame(profile, action.before)
            }

            is SuggestedAction.ExtendSilence -> {
                isSame(profile, action.before)
            }

            is SuggestedAction.EndSilence -> {
                isSame(profile, action.before)
            }

            is SuggestedAction.CreateAnnotation -> {
                hasTarget(profile, action.target)
            }

            is SuggestedAction.ChangeAnnotation -> {
                isSame(profile = profile, id = action.id, dashboardUid = action.dashboardUid, before = action.before)
            }

            is SuggestedAction.DeleteAnnotation -> {
                isSame(profile = profile, id = action.id, dashboardUid = action.dashboardUid, before = action.before)
            }

            is SuggestedAction.Star -> {
                hasDashboard(profile, action.uid) {
                    it.title == action.dashboard && it.isStarred != action.isStarred
                }
            }

            is SuggestedAction.SaveQuery -> {
                Outcome.Success(
                    services.queries
                        .log(profile.id)
                        .first()
                        .isCurrentFor(action),
                )
            }

            is SuggestedAction.ChangeNotifications -> {
                Outcome.Success(services.notifications.store.valuesOf(profile.id) == action.before)
            }
        }

    private suspend fun isSame(
        profile: Profile,
        silence: Silence,
    ): Outcome<Boolean> =
        services.silences.control.silences(profile).then { all ->
            val now = all.find { it.id == silence.id }
            val isAlive = now != null && now.state != SilenceState.EXPIRED && now.end > moments.now()
            Outcome.Success(isAlive && now.copy(state = silence.state) == silence)
        }

    private suspend fun isSame(
        profile: Profile,
        id: Long,
        dashboardUid: String?,
        before: AnnotationDraft,
    ): Outcome<Boolean> =
        services.dashboards.annotations.find(profile, id, dashboardUid).then { now ->
            Outcome.Success(now?.toDraft() == before)
        }

    private suspend fun hasDashboard(
        profile: Profile,
        uid: String,
        isSame: (Dashboard) -> Boolean,
    ): Outcome<Boolean> {
        val now = services.dashboards.catalog.load(profile, uid)
        val isGone = now is Outcome.Failure && now.error == StackError.NotFound
        return if (isGone) Outcome.Success(false) else now.then { Outcome.Success(isSame(it)) }
    }

    // Without a dashboard there is nothing that another person could change.
    private suspend fun hasTarget(
        profile: Profile,
        named: NamedTarget,
    ): Outcome<Boolean> =
        when (named) {
            is NamedTarget.Panel -> hasDashboard(profile, named.target.dashboardUid) { it.hasPanelOf(named) }
            is NamedTarget.Dashboard -> hasDashboard(profile, named.target.dashboardUid) { it.title == named.dashboard }
            NamedTarget.Organisation -> Outcome.Success(true)
        }

    private fun Dashboard.hasPanelOf(named: NamedTarget.Panel): Boolean =
        title == named.dashboard &&
            rows.any { row -> row.panels.any { it.id == named.target.panelId && it.title == named.panel } }
}

/** True if the query that the action replaces is still the one with this name. */
internal fun QueryLog.isCurrentFor(action: SuggestedAction.SaveQuery): Boolean =
    named(action.query.name) == action.before

internal fun QueryLog.named(name: String): QueryLog.Saved? = saved.find { it.name == name }
