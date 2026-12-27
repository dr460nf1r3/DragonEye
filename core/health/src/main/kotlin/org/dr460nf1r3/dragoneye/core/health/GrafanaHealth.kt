package org.dr460nf1r3.dragoneye.core.health

public data class GrafanaHealth(
    /** Null if the configuration of Grafana hides it. */
    val version: String?,
    val isDatabaseWorking: Boolean,
)
