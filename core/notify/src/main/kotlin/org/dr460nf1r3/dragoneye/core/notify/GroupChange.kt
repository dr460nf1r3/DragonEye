package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import java.time.Instant

/** What the user knows of one alert group, compared with its [alerts]. */
internal class GroupChange(
    val key: NotificationKey,
    private val labels: Map<String, String>,
    alerts: List<Alert>,
    private val known: Map<Fingerprint, Instant>,
    private val scope: RefreshScope,
    private val deliveryOf: (AlertSeverity) -> Delivery,
) {
    val visible: List<Alert> =
        alerts
            .asSequence()
            .filter { it.state == AlertState.ACTIVE }
            .distinctBy(Alert::fingerprint)
            .filter { it.isKnown() || isWanted(it) }
            .sortedWith(compareBy(Alert::severity).thenByDescending(Alert::startedAt))
            .toList()
    val state: Map<Fingerprint, Instant> = visible.associate { it.fingerprint to it.startedAt }

    /** Has a silenced alert too, because its silence can end before the alert does. */
    val waiting: List<Fingerprint> = alerts.map(Alert::fingerprint).filter { it in scope && it !in state }

    fun notification(): AlertNotification? {
        val fresh = visible.filterNot { it.isKnown() }
        val isRepeated = scope is RefreshScope.Alerts && visible.any { it.isKnown() && it.fingerprint in scope }
        val hasChanged = state != known || isRepeated
        return AlertNotification(
            key = key,
            labels = labels,
            alerts = visible,
            delivery = fresh.maxOfOrNull { deliveryOf(it.severity) } ?: Delivery.SILENT,
            isUpdateOnly = fresh.isEmpty() && !isRepeated,
            fresh = fresh.mapTo(mutableSetOf(), Alert::fingerprint),
        ).takeIf { visible.isNotEmpty() && hasChanged }
    }

    private fun isWanted(alert: Alert) = alert.fingerprint in scope && deliveryOf(alert.severity) != Delivery.NONE

    private fun Alert.isKnown() = known[fingerprint] == startedAt
}
