package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
internal data class ConfigFromDataOptions(
    val configRefId: String = "config",
    val mappings: List<FieldMapping> = emptyList(),
    /** The matcher of the fields to change. */
    val applyTo: JsonObject? = null,
)
