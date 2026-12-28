package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import java.time.Instant

/** The name is also the fingerprint. */
public fun groupOf(name: String): AlertGroup {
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
