package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import java.time.Instant

/** What the user knows of one alert group, compared with its [active] alerts. */
internal class GroupChange(
    val key: NotificationKey,
    private val labels: Map<String, String>,
    active: List<Alert>,
    private val known: Map<Fingerprint, Instant>,
    private val listed: Set<Fingerprint>?,
    private val deliveryOf: (AlertSeverity) -> Delivery,
) {
    val visible: List<Alert> =
        active
            .asSequence()
            .distinctBy(Alert::fingerprint)
            .filter { it.isKnown() || isWanted(it) }
            .sortedWith(compareBy(Alert::severity).thenByDescending(Alert::startedAt))
            .toList()
    val state: Map<Fingerprint, Instant> = visible.associate { it.fingerprint to it.startedAt }

    fun notification(): AlertNotification? {
        val fresh = visible.filterNot { it.isKnown() }
        val isRepeated = listed != null && visible.any { it.isKnown() && isListed(it) }
        val hasChanged = state != known || isRepeated
        return AlertNotification(
            key = key,
            labels = labels,
            alerts = visible,
            delivery = fresh.maxOfOrNull { deliveryOf(it.severity) } ?: Delivery.SILENT,
            isUpdateOnly = fresh.isEmpty() && !isRepeated,
        ).takeIf { visible.isNotEmpty() && hasChanged }
    }

    private fun isWanted(alert: Alert) = isListed(alert) && deliveryOf(alert.severity) != Delivery.NONE

    private fun isListed(alert: Alert) = listed == null || alert.fingerprint in listed

    private fun Alert.isKnown() = known[fingerprint] == startedAt
}
