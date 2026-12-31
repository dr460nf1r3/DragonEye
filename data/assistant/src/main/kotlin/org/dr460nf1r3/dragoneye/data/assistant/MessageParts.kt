package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolResult

internal const val OPENAI_HOST = "api.openai.com"

internal fun textMessage(
    role: String,
    text: String,
): JsonObject = jsonOf("role" to role, "content" to text)

/** The formats of OpenAI have no field for a tool that failed. */
internal fun ToolResult.markedContent(): String = if (isError) "Error: $content" else content
