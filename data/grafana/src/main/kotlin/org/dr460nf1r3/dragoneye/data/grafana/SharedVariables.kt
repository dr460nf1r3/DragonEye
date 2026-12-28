package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject

/** The variables that the organization and the folder of a dashboard have, in the v2 form. */
internal data class SharedVariables(
    val global: List<JsonObject> = emptyList(),
    val folder: List<JsonObject> = emptyList(),
)
