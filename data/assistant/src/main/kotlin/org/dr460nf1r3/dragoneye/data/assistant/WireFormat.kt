package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelRequest

/** One of the three requests that a model server can have. */
internal interface WireFormat {
    /** The path after `/v1/`. */
    val path: String

    /** The host whose optional fields the app uses. Another server can refuse an unknown field. */
    val officialHost: String

    /**
     * The messages come last, and nothing in them depends on a later message. A longer conversation thus begins with
     * the same text, which a prompt cache and the check of some models need.
     */
    fun body(
        request: ModelRequest,
        isOfficial: Boolean,
    ): JsonObject

    fun reader(): AnswerReader
}

internal fun ApiFormat.wire(): WireFormat =
    when (this) {
        ApiFormat.ANTHROPIC -> AnthropicFormat
        ApiFormat.OPENAI_RESPONSES -> ResponsesFormat
        ApiFormat.OPENAI_CHAT -> ChatFormat
    }
