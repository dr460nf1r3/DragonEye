package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.time.Clock
import java.time.ZoneId

/**
 * Makes the notifications of a profile equal to its alerts. Polling and the push both use it, so the app must have only
 * one of it. The [zone] is a function, because the phone can travel while the app runs.
 */
public class AlertNotifier(
    private val source: AlertSource,
    private val store: NotificationStore,
    private val display: NotificationDisplay,
    private val clock: Clock,
    private val zone: () -> ZoneId,
) {
    private val turn = Mutex()

    /** Without a [message], each alert that the user did not see is new. */
    public suspend fun refresh(
        profile: Profile,
        message: PushMessage? = null,
    ): Outcome<Unit> =
        turn.withLock {
            if (display.canShow()) showAlerts(profile, message) else DONE
        }

    private suspend fun showAlerts(
        profile: Profile,
        message: PushMessage?,
    ): Outcome<Unit> {
        val state = store.state(profile.id).first()
        return when (val groups = source.groups(profile)) {
            is Outcome.Success -> {
                val plan = planOf(groups.value.filter { it.isFor(state.receivers) }, state, message)
                display.show(profile, plan)
                store.updateState(profile.id) { it.copy(shown = plan.shown) }
                DONE
            }

            is Outcome.Failure -> {
                if (message != null && message.hasNews(state)) report(profile, groups.error)
                groups
            }
        }
    }

    private suspend fun planOf(
        groups: List<AlertGroup>,
        state: ProfileNotifications,
        message: PushMessage?,
    ): NotificationPlan {
        val listed = message?.takeIf(PushMessage::isComplete)?.run { (firing + resolved).toSet() }
        val rules = store.rules.first()
        val now = clock.instant().atZone(zone())
        return planNotifications(groups, state.shown, listed) { rules.deliveryOf(it, now) }
    }

    private suspend fun report(
        profile: Profile,
        error: StackError,
    ) {
        val delivery = store.rules.first().deliveryOf(UNKNOWN_SEVERITY, clock.instant().atZone(zone()))
        if (delivery != Delivery.NONE) display.showUnreadable(profile, error, delivery)
    }

    private fun PushMessage.hasNews(state: ProfileNotifications): Boolean {
        val known: Set<Fingerprint> = state.shown.values.flatMapTo(mutableSetOf()) { it.keys }
        return !isComplete || firing.any { it !in known }
    }

    private fun AlertGroup.isFor(receivers: Set<String>) =
        receivers.isEmpty() || receiver == null || receiver in receivers

    private companion object {
        /** Nobody knows the severity of an alert that the app cannot read, so it has the rule of the worst one. */
        val UNKNOWN_SEVERITY = AlertSeverity.CRITICAL
        val DONE = Outcome.Success(Unit)
    }
}
