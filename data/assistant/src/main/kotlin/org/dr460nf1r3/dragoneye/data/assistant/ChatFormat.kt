package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelRequest
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolDescription
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolResult

internal object ChatFormat : WireFormat {
    override val path = "chat/completions"
    override val officialHost = OPENAI_HOST

    override fun body(
        request: ModelRequest,
        isOfficial: Boolean,
    ): JsonObject {
        val prompt = request.prompt.ifBlank { null }?.let { textMessage(role = "system", text = it) }
        return jsonOf(
            "model" to request.connection.model,
            "stream" to true,
            "stream_options" to if (isOfficial) jsonOf("include_usage" to true) else null,
            "tools" to request.tools.map(::toolOf).ifEmpty { null },
            "messages" to listOfNotNull(prompt) + request.messages.flatMap(::messagesOf),
        )
    }

    override fun reader(): AnswerReader = ChatReader()

    private fun toolOf(tool: ToolDescription): JsonObject {
        val function = jsonOf("name" to tool.name, "description" to tool.description, "parameters" to tool.schema)
        return jsonOf("type" to "function", "function" to function)
    }

    private fun messagesOf(message: ModelMessage): List<JsonElement> =
        when (message) {
            is ModelMessage.User -> listOf(textMessage(role = "user", text = message.text))
            is ModelMessage.Answer -> listOf(message.raw)
            is ModelMessage.Results -> message.results.map(::resultOf)
        }

    private fun resultOf(result: ToolResult): JsonObject =
        jsonOf("role" to "tool", "tool_call_id" to result.callId, "content" to result.markedContent())
}
