package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint

/** The changes that make the notifications of a profile equal to its alerts. */
public data class NotificationPlan(
    val show: List<AlertNotification>,
    val cancel: Set<NotificationKey>,
    /** The state after the changes. */
    val shown: ShownAlerts,
)

/**
 * Compares the [groups] of Alertmanager with what the user already saw. A push has the alerts that the relay [listed].
 * Another alert then stays new, because Alertmanager did not send it to the relay. Null accepts each alert.
 */
public fun planNotifications(
    groups: List<AlertGroup>,
    shown: ShownAlerts,
    listed: Set<Fingerprint>?,
    deliveryOf: (AlertSeverity) -> Delivery,
): NotificationPlan {
    val changes =
        groups.groupBy(AlertGroup::labels).map { (labels, sameLabels) ->
            val key = NotificationKey.forLabels(labels)
            GroupChange(
                key = key,
                labels = labels,
                active = sameLabels.flatMap(AlertGroup::alerts).filter { it.state == AlertState.ACTIVE },
                known = shown[key].orEmpty(),
                listed = listed,
                deliveryOf = deliveryOf,
            )
        }
    val state = changes.filter { it.visible.isNotEmpty() }.associate { it.key to it.state }
    return NotificationPlan(
        show = changes.mapNotNull(GroupChange::notification),
        cancel = shown.keys - state.keys,
        shown = state,
    )
}
