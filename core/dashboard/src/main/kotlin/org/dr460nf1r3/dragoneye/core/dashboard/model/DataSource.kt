package org.dr460nf1r3.dragoneye.core.dashboard.model

/** A data source of Grafana. The [type] is the ID of its plugin, for example `prometheus`. */
public data class DataSource(
    val uid: String,
    val name: String,
    val type: String,
    val isDefault: Boolean,
    /** The time between two samples, for example `30s`. Null if Grafana does not know it. */
    val scrapeInterval: String? = null,
    /** The most log lines in an answer of Loki. Null if its settings do not have it. */
    val maxLines: Int? = null,
)
