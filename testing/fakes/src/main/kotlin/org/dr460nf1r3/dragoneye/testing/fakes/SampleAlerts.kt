package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import java.time.Duration
import java.time.Instant

private const val ALERT_NAME = "alertname"

/** The name is also the fingerprint. */
public fun groupOf(name: String): AlertGroup {
    val alert =
        Alert(
            fingerprint = Fingerprint(name),
            labels = mapOf(ALERT_NAME to name, "severity" to "critical"),
            annotations = emptyMap(),
            state = AlertState.ACTIVE,
            receivers = listOf("default"),
            startedAt = Instant.EPOCH,
            silencedBy = emptyList(),
            generatorUrl = null,
        )
    return AlertGroup(labels = mapOf(ALERT_NAME to name), receiver = "default", alerts = listOf(alert))
}

/** A silence of 1970, which ends after an hour. */
public fun sampleSilence(state: SilenceState): Silence =
    Silence(
        id = SilenceId("sample"),
        matchers = listOf(LabelMatcher(name = ALERT_NAME, value = "InstanceDown")),
        start = Instant.EPOCH,
        end = Instant.EPOCH + Duration.ofHours(1),
        creator = "dragon",
        comment = "Maintenance",
        annotations = emptyMap(),
        state = state,
    )
