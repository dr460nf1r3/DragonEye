package org.dr460nf1r3.dragoneye.push.notifications

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.AlertNotification
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.notify.NotificationPlan
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import java.time.Instant

internal val STARTED: Instant = Instant.parse("2026-12-27T06:00:00Z")
internal val NODE = NotificationKey("node")
internal val OFFICE = SAMPLE_PROFILE.copy(id = ProfileId("office"), name = "Office")

internal fun firing(
    name: String,
    severity: String = "critical",
    summary: String? = null,
): Alert {
    val labels = mapOf("alertname" to name, "severity" to severity, "instance" to "secret-host")
    return Alert(
        labels = labels,
        annotations = summary?.let { mapOf("summary" to it) }.orEmpty(),
        fingerprint = Fingerprint(name.lowercase()),
        startedAt = STARTED,
        state = AlertState.ACTIVE,
        silencedBy = emptyList(),
        receivers = emptyList(),
        generatorUrl = null,
    )
}

internal fun notificationOf(
    vararg alerts: Alert,
    key: NotificationKey = NODE,
    delivery: Delivery = Delivery.SOUND,
    isUpdateOnly: Boolean = false,
) = AlertNotification(
    key = key,
    labels = mapOf("job" to "node"),
    alerts = alerts.toList(),
    delivery = delivery,
    isUpdateOnly = isUpdateOnly,
)

internal fun planOf(vararg notifications: AlertNotification) =
    NotificationPlan(show = notifications.toList(), cancel = emptySet(), shown = emptyMap())

internal fun cancelOf(key: NotificationKey) =
    NotificationPlan(show = emptyList(), cancel = setOf(key), shown = emptyMap())
