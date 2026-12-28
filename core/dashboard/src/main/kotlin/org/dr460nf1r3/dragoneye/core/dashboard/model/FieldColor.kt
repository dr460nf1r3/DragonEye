package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The mode is the name that Grafana uses, for example `thresholds` or `palette-classic`. */
@Serializable
public data class FieldColor(
    val mode: String,
    val fixed: String?,
)
