package org.dr460nf1r3.dragoneye.feature.alerts

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState

/** The states by the fingerprint of the alert. */
internal data class AlertStates(
    val byFingerprint: Map<String, AlertState>,
) {
    constructor(alerts: List<Alert>) : this(alerts.associate { it.fingerprint.value to it.state })
}

/** The fingerprints of the alerts that changed, started or ended after the [old] states. */
internal fun AlertStates.changesFrom(old: AlertStates): Set<String> =
    (old.byFingerprint.keys + byFingerprint.keys).filterTo(mutableSetOf()) {
        old.byFingerprint[it] != byFingerprint[it]
    }
