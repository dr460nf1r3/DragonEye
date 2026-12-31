package org.dr460nf1r3.dragoneye.core.assistant.model

import kotlinx.serialization.Serializable

/** The [input] is the text of the model. It can be anything, also no valid JSON. */
@Serializable
public data class ToolCall(
    val id: String,
    val name: String,
    val input: String,
)
