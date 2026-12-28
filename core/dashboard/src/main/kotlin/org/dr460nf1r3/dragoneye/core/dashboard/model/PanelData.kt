package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The result of one panel. [errors] has the message of each failed query by its reference ID. */
@Serializable
public data class PanelData(
    val frames: List<Frame>,
    val errors: Map<String, String>,
    /** The transformations that the app does not have. If there is one, the [frames] are as the queries gave them. */
    val unsupportedTransformations: List<String> = emptyList(),
    /** The rows of a list panel. Null for any other type. */
    val items: PanelItems? = null,
    /** The expressions of the panel that must not be used for the [frames]. */
    val refusedRegexes: List<RefusedRegex> = emptyList(),
)
