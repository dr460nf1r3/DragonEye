package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint

/** The changes that make the notifications of a profile equal to its alerts. */
public data class NotificationPlan(
    val show: List<AlertNotification>,
    val cancel: Set<NotificationKey>,
    /** The state after the changes. */
    val shown: ShownAlerts,
    /** The alerts of the scope that did not end and that the user still cannot see. */
    val waiting: Set<Fingerprint> = emptySet(),
)

/**
 * Compares the [groups] of Alertmanager with what the user already saw. Only an alert of the [scope] can be
 * new, because Alertmanager did not send another one to the relay.
 */
public fun planNotifications(
    groups: List<AlertGroup>,
    shown: ShownAlerts,
    scope: RefreshScope,
    deliveryOf: (AlertSeverity) -> Delivery,
): NotificationPlan {
    val changes =
        groups.groupBy(AlertGroup::labels).map { (labels, sameLabels) ->
            val key = NotificationKey.forLabels(labels)
            GroupChange(
                key = key,
                labels = labels,
                alerts = sameLabels.flatMap(AlertGroup::alerts),
                known = shown[key].orEmpty(),
                scope = scope,
                deliveryOf = deliveryOf,
            )
        }
    val state = changes.filter { it.visible.isNotEmpty() }.associate { it.key to it.state }
    return NotificationPlan(
        show = changes.mapNotNull(GroupChange::notification),
        cancel = shown.keys - state.keys,
        shown = state,
        waiting = changes.flatMapTo(mutableSetOf(), GroupChange::waiting),
    )
}
