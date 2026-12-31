package org.dr460nf1r3.dragoneye.core.assistant.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** A part of the conversation as the model gets it. A sent message never changes, because some models refuse that. */
@Serializable
public sealed interface ModelMessage {
    @Serializable
    public data class User(
        val text: String,
    ) : ModelMessage

    @Serializable
    public data class Results(
        val results: List<ToolResult>,
    ) : ModelMessage

    /** The model gets its own answer back as [raw], also the parts that the app does not understand. */
    @Serializable
    public data class Answer(
        val text: String,
        val calls: List<ToolCall>,
        val raw: JsonElement,
    ) : ModelMessage
}
