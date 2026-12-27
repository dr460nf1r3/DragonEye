package org.dr460nf1r3.dragoneye.core.dashboard.model

/** A data source of Grafana. The [type] is the ID of its plugin, for example `prometheus`. */
public data class DataSource(
    val uid: String,
    val name: String,
    val type: String,
    val isDefault: Boolean,
)
