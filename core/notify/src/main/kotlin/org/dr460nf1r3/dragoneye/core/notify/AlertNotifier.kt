package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.alerts.AlertScope
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.accepts
import org.dr460nf1r3.dragoneye.core.alerts.limitedTo
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.time.Clock
import java.time.ZoneId
import kotlin.coroutines.cancellation.CancellationException

/**
 * Makes the notifications of a profile equal to its alerts. Polling and the push both use it, so the app must have
 * only one of it. The [zone] is a function, because the phone can travel while the app runs. The [listener] hears of a
 * refresh after its end, so it cannot hold the next one.
 */
public class AlertNotifier(
    private val source: AlertSource,
    private val shown: ShownNotifications,
    private val clock: Clock,
    private val investigations: InvestigationStore,
    private val listener: NewAlertListener,
    private val zone: () -> ZoneId,
) {
    private val store = shown.store
    private val display = shown.display
    private val turn = Mutex()

    /**
     * Also shows what an earlier refresh could not show. A failure to save the state after that is not a failure of
     * the refresh, because another attempt would make the same sounds again.
     */
    public suspend fun refresh(
        profile: Profile,
        scope: RefreshScope = RefreshScope.Everything(),
    ): Outcome<Unit> {
        val refresh =
            turn.withLock {
                if (display.canShow()) showAlerts(profile, scope) else Refreshed(shown.keep(profile, scope))
            }
        tell(profile, refresh)
        return refresh.outcome
    }

    private suspend fun showAlerts(
        profile: Profile,
        scope: RefreshScope,
    ): Refreshed {
        val state = store.state(profile.id).first()
        return when (val groups = source.groups(profile)) {
            is Outcome.Success -> {
                val all = state.waiting + scope
                val permitted = groups.value.filter { it.isFor(state.receivers) }.limitedTo(state.scopeFor(all))
                show(profile, planOf(permitted, state, all), permitted.keys())
            }

            is Outcome.Failure -> {
                shown.keep(profile, scope)
                if (scope.hasNews(state)) report(profile, groups.error)
                Refreshed(groups)
            }
        }
    }

    private suspend fun show(
        profile: Profile,
        plan: NotificationPlan,
        groups: Set<NotificationKey>,
    ): Refreshed {
        var refresh = Refreshed(Outcome.Success(Unit))
        shown.change(profile) {
            val now = clock.instant()
            val before = investigations.state(profile.id).first()
            val after = before.refreshed(visible = plan.shown.keys, silenced = groups, now = now)
            val show = plan.show.map { it.copy(investigation = after.groups[it.key]?.state) }
            display.show(profile, plan.copy(show = show))
            store.updateState(profile.id) {
                it.copy(shown = plan.shown, waiting = RefreshScope.Alerts(plan.waiting))
            }
            if (after != before) {
                investigations.updateState(profile.id) {
                    it.refreshed(visible = plan.shown.keys, silenced = groups, now = now)
                }
                val stopped = after.groups.filter { (group, work) -> work != before.groups[group] }.keys
                (stopped - show.map { it.key }.toSet()).forEach { display.showInvestigation(profile, it, null) }
            }
            refresh =
                refresh.copy(
                    news = show.filter { it.fresh.isNotEmpty() },
                    gone = before.groups.keys - after.groups.keys,
                )
        }
        return refresh
    }

    // The user can see the alerts by now, and another attempt would repeat their sounds.
    private suspend fun tell(
        profile: Profile,
        refresh: Refreshed,
    ) {
        try {
            if (refresh.gone.isNotEmpty()) listener.onGone(profile, refresh.gone)
            if (refresh.news.isNotEmpty()) listener.onShown(profile, refresh.news)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Throwable) {
            return
        }
    }

    private suspend fun planOf(
        groups: List<AlertGroup>,
        state: ProfileNotifications,
        scope: RefreshScope,
    ): NotificationPlan {
        val rules = store.rules.first()
        val now = clock.instant().atZone(zone())
        return planNotifications(groups, state.shown, scope) { rules.deliveryOf(it, now) }
    }

    private suspend fun report(
        profile: Profile,
        error: StackError,
    ) {
        val delivery = store.rules.first().deliveryOf(UNKNOWN_SEVERITY, clock.instant().atZone(zone()))
        if (delivery != Delivery.NONE) shown.report(profile) { display.showUnreadable(profile, error, delivery) }
    }

    private fun RefreshScope.hasNews(state: ProfileNotifications): Boolean =
        when (this) {
            is RefreshScope.Everything -> {
                isAnnounced
            }

            is RefreshScope.Alerts -> {
                val known: Set<Fingerprint> = state.shown.values.flatMapTo(mutableSetOf()) { it.keys }
                fingerprints.any { it !in known }
            }
        }

    private fun AlertGroup.isFor(receivers: Set<String>) =
        receivers.isEmpty() || receiver == null || receiver in receivers

    // The relay already checked each alert that it names, and the account on the phone can be older than its limits.
    private fun ProfileNotifications.scopeFor(refresh: RefreshScope): AlertScope {
        val operator = if (refresh is RefreshScope.Everything) account?.scope else null
        return (operator ?: AlertScope.EVERYTHING).limitedTo(matchers)
    }

    private fun List<AlertGroup>.limitedTo(scope: AlertScope): List<AlertGroup> =
        map { group -> group.copy(alerts = group.alerts.filter { scope.accepts(it.labels) }) }
            .filter { it.alerts.isNotEmpty() }

    private fun List<AlertGroup>.keys(): Set<NotificationKey> = map { NotificationKey.forLabels(it.labels) }.toSet()

    private data class Refreshed(
        val outcome: Outcome<Unit>,
        /** The notifications with a new alert. */
        val news: List<AlertNotification> = emptyList(),
        /** The groups that lost their investigation. */
        val gone: Set<NotificationKey> = emptySet(),
    )

    private companion object {
        /** Nobody knows the severity of an alert that the app cannot read, so it has the rule of the worst one. */
        val UNKNOWN_SEVERITY = AlertSeverity.CRITICAL
    }
}
