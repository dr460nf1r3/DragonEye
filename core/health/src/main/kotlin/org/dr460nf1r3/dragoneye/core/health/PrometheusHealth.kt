package org.dr460nf1r3.dragoneye.core.health

import java.time.Instant

public data class PrometheusHealth(
    val version: Reading<String>,
    val runtime: Reading<Runtime>,
    val storage: Reading<Storage>,
    /** The targets that are down. */
    val targets: Reading<Share>,
    /** The rules whose last evaluation failed. */
    val rules: Reading<Share>,
) {
    public data class Runtime(
        val startedAt: Instant,
        val configuration: ConfigurationReload,
        /** As Prometheus writes it, for example `15d` or `15d or 10GiB`. */
        val retention: String,
        /** How often the storage was damaged since the start. */
        val corruptions: Int,
    )

    public data class Storage(
        /** The series that got a sample in the last hours. */
        val series: Long,
        val bytes: Long,
    )

    /** How many of the [total] have a problem. */
    public data class Share(
        val failed: Int,
        val total: Int,
    )
}
