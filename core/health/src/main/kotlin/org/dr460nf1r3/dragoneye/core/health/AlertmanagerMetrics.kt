package org.dr460nf1r3.dragoneye.core.health

/** What only the metrics of Alertmanager tell. Grafana does not forward them, so they come from Prometheus. */
public data class AlertmanagerMetrics(
    val configuration: Reading<ConfigurationReload>,
    /** The integrations that failed in the last [FAILURE_HOURS] hours, the worst one first. Empty is a good sign. */
    val failures: Reading<List<Failures>>,
) {
    public data class Failures(
        /** The name of Alertmanager, for example `webhook`. */
        val integration: String,
        /** Prometheus calculates the increase, so it is not exact. */
        val count: Long,
    )

    public companion object {
        public const val FAILURE_HOURS: Int = 24
    }
}
