package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/** One step that changes the result of a panel before the panel draws it. */
@Serializable
public data class Transformation(
    /** The ID that Grafana has, for example `organize`. */
    val id: String,
    /** As the dashboard has them, because each transformation has other ones. */
    val options: JsonObject,
    /** The matcher of the frames that the step changes. Null means all frames. */
    val filter: JsonObject? = null,
)
