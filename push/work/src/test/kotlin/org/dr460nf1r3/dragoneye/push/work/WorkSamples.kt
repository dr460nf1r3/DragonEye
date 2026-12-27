package org.dr460nf1r3.dragoneye.push.work

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import java.time.Instant

private val DEVICE = DeviceId("8d8ac610-566d-4ef0-9c22-186b2a5ed793")
internal val WITH_RELAY = SAMPLE_PROFILE.copy(alertmanagerUid = "alertmanager", relayUrl = "https://relay.example.org")
internal val WITHOUT_RELAY = WITH_RELAY.copy(relayUrl = null)

internal fun messageOf(vararg alerts: String) =
    PushMessage(DEVICE, firing = alerts.map(::Fingerprint), resolved = emptyList())

/** The name is also the fingerprint. */
internal fun groupOf(name: String): AlertGroup {
    val alert =
        Alert(
            fingerprint = Fingerprint(name),
            labels = mapOf("alertname" to name, "severity" to "critical"),
            annotations = emptyMap(),
            state = AlertState.ACTIVE,
            receivers = listOf("default"),
            startedAt = Instant.EPOCH,
            silencedBy = emptyList(),
            generatorUrl = null,
        )
    return AlertGroup(labels = mapOf("alertname" to name), receiver = "default", alerts = listOf(alert))
}
