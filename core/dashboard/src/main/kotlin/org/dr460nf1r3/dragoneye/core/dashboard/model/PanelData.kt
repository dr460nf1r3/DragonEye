package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The result of the queries of one panel. [errors] has the message of each failed query by its reference ID. */
@Serializable
public data class PanelData(
    val frames: List<Frame>,
    val errors: Map<String, String>,
)
