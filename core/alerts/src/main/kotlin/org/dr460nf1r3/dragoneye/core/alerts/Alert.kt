package org.dr460nf1r3.dragoneye.core.alerts

import java.time.Instant

/** An alert that fires now. Alertmanager does not give the alerts that are resolved. */
public data class Alert(
    val fingerprint: Fingerprint,
    val labels: Map<String, String>,
    val annotations: Map<String, String>,
    val state: AlertState,
    val receivers: List<String>,
    val startedAt: Instant,
    /** The silences that are active for the alert now. */
    val silencedBy: List<SilenceId>,
    /** The page of the rule in Prometheus. */
    val generatorUrl: String?,
) {
    val severity: AlertSeverity
        get() = AlertSeverity.find(labels)
}
