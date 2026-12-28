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

/**
 * Makes the notifications of a profile equal to its alerts. Polling and the push both use it, so the app must have
 * only one of it. The [zone] is a function, because the phone can travel while the app runs.
 */
public class AlertNotifier(
    private val source: AlertSource,
    private val board: NotificationBoard,
    private val clock: Clock,
    private val zone: () -> ZoneId,
) {
    private val store = board.store
    private val display = board.display
    private val turn = Mutex()

    /**
     * Also shows what an earlier refresh could not show. A failure to save the state after that is not a failure of
     * the refresh, because another attempt would make the same sounds again.
     */
    public suspend fun refresh(
        profile: Profile,
        scope: RefreshScope = RefreshScope.Everything(),
    ): Outcome<Unit> =
        turn.withLock {
            if (display.canShow()) showAlerts(profile, scope) else keep(profile, scope)
        }

    private suspend fun showAlerts(
        profile: Profile,
        scope: RefreshScope,
    ): Outcome<Unit> {
        val page = board.open(profile.id)
        val state = store.state(profile.id).first()
        return when (val groups = source.groups(profile)) {
            is Outcome.Success -> {
                val all = state.waiting + scope
                val permitted = groups.value.filter { it.isFor(state.receivers) }.limitedTo(state.scopeFor(all))
                val plan = planOf(permitted, state, all)
                page.change {
                    display.show(profile, plan)
                    store.updateState(profile.id) {
                        it.copy(shown = plan.shown, waiting = RefreshScope.Alerts(plan.waiting))
                    }
                }
                Outcome.Success(Unit)
            }

            is Outcome.Failure -> {
                keep(profile, scope)
                if (scope.hasNews(state)) report(profile, groups.error)
                groups
            }
        }
    }

    // No other message names these alerts again until Alertmanager repeats them.
    private suspend fun keep(
        profile: Profile,
        scope: RefreshScope,
    ): Outcome<Unit> =
        store.updateState(profile.id) { state ->
            val all = state.waiting + scope
            state.copy(waiting = if (all is RefreshScope.Alerts) RefreshScope.naming(all.fingerprints) else all)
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
        if (delivery != Delivery.NONE) display.showUnreadable(profile, error, delivery)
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

    private companion object {
        /** Nobody knows the severity of an alert that the app cannot read, so it has the rule of the worst one. */
        val UNKNOWN_SEVERITY = AlertSeverity.CRITICAL
    }
}
