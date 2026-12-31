package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall

private const val FUNCTION = "function"
private const val ARGUMENTS = "arguments"

/** A call of a tool in the format of `chat/completions`. Only its arguments arrive in pieces. */
internal class ChatCall(
    val index: Int?,
) {
    private val call = GrowingObject()
    private val function = GrowingObject()
    val id: String get() = call.text("id")

    fun add(piece: JsonObject) {
        call.addOnce((piece - "index" - FUNCTION).withoutEmptyTexts())
        val part = piece.child(FUNCTION).orEmpty()
        function.addOnce((part - ARGUMENTS).withoutEmptyTexts())
        function.add(part.filterKeys { it == ARGUMENTS })
    }

    fun toJson(): JsonObject = call.toJson().with(FUNCTION to function.toJson())

    fun toCall(): ToolCall =
        ToolCall(
            id = requireNotNull(id.ifEmpty { null }) { "A call without an ID" },
            name = function.text("name"),
            input = function.text(ARGUMENTS),
        )

    // The first piece can have an empty field whose text comes later.
    private fun Map<String, JsonElement>.withoutEmptyTexts() = filterValues { "$it" != "\"\"" }
}
