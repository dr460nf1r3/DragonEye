package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/** One query of a panel. */
@Serializable
public data class Target(
    val refId: String,
    val sourceUid: String,
    /** The query text. The data source itself replaces the `$__interval` and `$__range` macros in it. */
    val expression: String,
    val legend: String?,
    val isInstant: Boolean,
    val isRange: Boolean,
    val format: String,
    val minStep: String?,
    /** The query as the dashboard has it, with the options that the app does not know. */
    val model: JsonObject,
)
