package org.dr460nf1r3.dragoneye.push.work

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.notify.RefreshScope
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import java.time.Instant

internal val WITH_RELAY = SAMPLE_PROFILE.copy(alertmanagerUid = "alertmanager", relayUrl = "https://relay.example.org")
internal val WITHOUT_RELAY = WITH_RELAY.copy(relayUrl = null)

internal fun scopeOf(vararg alerts: String) = RefreshScope.naming(alerts.map(::Fingerprint).toSet())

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

internal fun silenceUntil(
    end: Instant,
    id: String = "maintenance",
) = Silence(
    id = SilenceId(id),
    matchers = listOf(LabelMatcher(name = "alertname", value = "Disk")),
    start = Instant.EPOCH,
    end = end,
    creator = "Dragon",
    comment = "Maintenance",
    annotations = emptyMap(),
    state = SilenceState.ACTIVE,
)
