package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint

/** The notification of one alert group. It replaces the one with the same [key]. */
public data class AlertNotification(
    val key: NotificationKey,
    /** The labels by which Alertmanager made the group. */
    val labels: Map<String, String>,
    /** The worst one is first. The list is never empty. */
    val alerts: List<Alert>,
    /** [Delivery.SOUND] or [Delivery.SILENT]. */
    val delivery: Delivery,
    /** Show it only if the notification is still there, because the user can have removed it. */
    val isUpdateOnly: Boolean,
    /** The alerts that the user did not see before. */
    val fresh: Set<Fingerprint> = emptySet(),
    /** What the assistant knows about the group. Null if it does not investigate it. */
    val investigation: InvestigationState? = null,
) {
    /** Decides the notification channel. */
    val severity: AlertSeverity
        get() = alerts.first().severity
}
