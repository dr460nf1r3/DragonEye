package org.dr460nf1r3.dragoneye.core.health

import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus

/** The state of all services of a profile at one time. */
public data class StackHealth(
    val grafana: Reading<GrafanaHealth>,
    val prometheus: PrometheusHealth,
    val alertmanager: AlertmanagerHealth,
    val relay: Reading<RelayStatus>,
) {
    public data class AlertmanagerHealth(
        val status: Reading<AlertmanagerStatus>,
        val metrics: AlertmanagerMetrics,
    )
}
