package org.dr460nf1r3.dragoneye.core.assistant.model

import kotlinx.serialization.json.JsonObject

public data class ToolDescription(
    val name: String,
    val description: String,
    /** A JSON schema for an object. */
    val schema: JsonObject,
)
