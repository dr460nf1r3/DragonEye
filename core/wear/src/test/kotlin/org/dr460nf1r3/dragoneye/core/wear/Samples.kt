package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import java.time.Instant

internal val NOW: Instant = Instant.parse("2026-12-27T14:00:00Z")
internal val HOME = SAMPLE_PROFILE.copy(alertmanagerUid = "alertmanager")
internal val WORK = HOME.copy(id = ProfileId("work"), name = "Work")
internal val DISK = Fingerprint("00000000000000a1")

internal val ACT =
    WatchRequest.Act(
        id = "1",
        profile = HOME.id,
        alert = DISK,
        action = NotificationAction.ACKNOWLEDGE,
        lock = WatchLock.UNLOCKED,
        sentAt = NOW,
    )

internal fun assertAnswer(
    answer: WatchAnswer,
    reply: PhoneReply,
) = assertEquals(PhoneReply.Answered(answer), reply)

internal fun alert(
    fingerprint: Fingerprint = DISK,
    labels: Map<String, String> = mapOf("alertname" to "DiskFull", "severity" to "critical"),
    summary: String = "The disk is full",
    state: AlertState = AlertState.ACTIVE,
    startedAt: Instant = NOW,
) = Alert(
    fingerprint = fingerprint,
    labels = labels,
    annotations = mapOf("summary" to summary),
    state = state,
    receivers = listOf("default"),
    startedAt = startedAt,
    silencedBy = emptyList(),
    generatorUrl = "https://prometheus.example.org/graph",
)

internal fun named(
    name: String,
    severity: String,
    state: AlertState = AlertState.ACTIVE,
    startedAt: Instant = NOW,
) = alert(labels = mapOf("alertname" to name, "severity" to severity), state = state, startedAt = startedAt)
