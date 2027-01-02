package org.dr460nf1r3.dragoneye.push.notifications

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.AlertNotification
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.notify.NotificationPlan
import org.dr460nf1r3.dragoneye.core.notify.SilenceNotification
import org.dr460nf1r3.dragoneye.core.notify.SilencePlan
import org.dr460nf1r3.dragoneye.core.notify.Verdict
import org.dr460nf1r3.dragoneye.core.notify.Verdict.Advice
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import java.time.Duration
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
    investigation: InvestigationState? = null,
) = AlertNotification(
    key = key,
    labels = mapOf("job" to "node"),
    alerts = alerts.toList(),
    delivery = delivery,
    isUpdateOnly = isUpdateOnly,
    investigation = investigation,
)

internal val RUNNING = InvestigationState.Running(STARTED)

internal fun judged(
    advice: Advice = Advice.STEP_IN,
    reason: String? = "The database is down.",
) = InvestigationState.Judged(Verdict(advice, reason), at = STARTED + Duration.ofMinutes(1))

internal fun planOf(vararg notifications: AlertNotification) =
    NotificationPlan(show = notifications.toList(), cancel = emptySet(), shown = emptyMap())

internal fun cancelOf(key: NotificationKey) =
    NotificationPlan(show = emptyList(), cancel = setOf(key), shown = emptyMap())

internal val SILENCE_END: Instant = STARTED + Duration.ofMinutes(10)

internal val MAINTENANCE =
    Silence(
        id = SilenceId("maintenance"),
        matchers = listOf(LabelMatcher(name = "instance", value = "secret-host")),
        start = STARTED - Duration.ofHours(2),
        end = SILENCE_END,
        creator = "Dragon",
        comment = "New disk",
        annotations = emptyMap(),
        state = SilenceState.ACTIVE,
    )

internal fun silencePlanOf(
    silence: Silence = MAINTENANCE,
    delivery: Delivery = Delivery.SOUND,
    isUpdateOnly: Boolean = false,
    isOwn: Boolean = true,
): SilencePlan {
    val content =
        SilenceNotification(silence = silence, delivery = delivery, isUpdateOnly = isUpdateOnly, isOwn = isOwn)
    return SilencePlan(show = listOf(content), cancel = emptySet(), shown = emptyMap(), next = null)
}

internal val SILENCE_IS_OVER =
    SilencePlan(show = emptyList(), cancel = setOf(MAINTENANCE.id), shown = emptyMap(), next = null)
