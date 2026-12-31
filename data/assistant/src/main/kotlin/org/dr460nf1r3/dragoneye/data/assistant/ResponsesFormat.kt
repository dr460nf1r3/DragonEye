package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelRequest
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolDescription
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolResult

/** The server keeps nothing, so the encrypted reasoning comes to the phone and goes back with the next request. */
internal object ResponsesFormat : WireFormat {
    override val path = "responses"
    override val officialHost = OPENAI_HOST

    override fun body(
        request: ModelRequest,
        isOfficial: Boolean,
    ): JsonObject =
        jsonOf(
            "model" to request.connection.model,
            "stream" to true,
            "store" to false,
            "include" to listOf("reasoning.encrypted_content"),
            "instructions" to request.prompt.ifBlank { null },
            "tools" to request.tools.map(::toolOf).ifEmpty { null },
            "input" to request.messages.flatMap(::itemsOf),
        )

    override fun reader(): AnswerReader = ResponsesReader()

    // Without the last field, the server makes each optional field of the schema a required one.
    private fun toolOf(tool: ToolDescription): JsonObject =
        jsonOf(
            "type" to "function",
            "name" to tool.name,
            "description" to tool.description,
            "parameters" to tool.schema,
            "strict" to false,
        )

    private fun itemsOf(message: ModelMessage): List<JsonElement> =
        when (message) {
            is ModelMessage.User -> listOf(textMessage(role = "user", text = message.text))
            is ModelMessage.Results -> message.results.map(::outputOf)
            is ModelMessage.Answer -> message.raw as? JsonArray ?: listOf(message.raw)
        }

    private fun outputOf(result: ToolResult): JsonObject =
        jsonOf("type" to "function_call_output", "call_id" to result.callId, "output" to result.markedContent())
}
