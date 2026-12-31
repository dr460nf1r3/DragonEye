package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelRequest
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolDescription
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolResult

// The format needs a limit, which includes the thinking. A local model can refuse one that is larger than its memory.
private const val OFFICIAL_LIMIT = 32_000
private const val OTHER_LIMIT = 16_000
private const val CONTENT = "content"

internal object AnthropicFormat : WireFormat {
    override val path = "messages"
    override val officialHost = "api.anthropic.com"

    override fun body(
        request: ModelRequest,
        isOfficial: Boolean,
    ): JsonObject =
        jsonOf(
            "model" to request.connection.model,
            "max_tokens" to if (isOfficial) OFFICIAL_LIMIT else OTHER_LIMIT,
            "stream" to true,
            "cache_control" to if (isOfficial) jsonOf("type" to "ephemeral") else null,
            "system" to request.prompt.ifBlank { null },
            "tools" to request.tools.map(::toolOf).ifEmpty { null },
            "messages" to request.messages.mapNotNull(::messageOf),
        )

    override fun reader(): AnswerReader = AnthropicReader()

    private fun toolOf(tool: ToolDescription): JsonObject =
        jsonOf("name" to tool.name, "description" to tool.description, "input_schema" to tool.schema)

    // The server refuses a message without content.
    private fun messageOf(message: ModelMessage): JsonObject? =
        when (message) {
            is ModelMessage.User -> {
                textMessage(role = "user", text = message.text)
            }

            is ModelMessage.Results -> {
                jsonOf("role" to "user", CONTENT to message.results.map(::resultOf))
            }

            is ModelMessage.Answer -> {
                if (message.raw ==
                    JsonArray(emptyList())
                ) {
                    null
                } else {
                    jsonOf("role" to "assistant", CONTENT to message.raw)
                }
            }
        }

    private fun resultOf(result: ToolResult): JsonObject =
        jsonOf(
            "type" to "tool_result",
            "tool_use_id" to result.callId,
            CONTENT to result.content,
            "is_error" to if (result.isError) true else null,
        )
}
