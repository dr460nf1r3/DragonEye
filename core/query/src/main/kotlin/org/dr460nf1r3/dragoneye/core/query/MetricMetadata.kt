package org.dr460nf1r3.dragoneye.core.query

public data class MetricMetadata(
    /** The word of Prometheus, for example `counter`. */
    val type: String,
    val help: String,
)
