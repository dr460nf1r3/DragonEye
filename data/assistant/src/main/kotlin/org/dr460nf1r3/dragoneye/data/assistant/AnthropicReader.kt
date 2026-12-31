package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.TokenUsage
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall
import java.util.TreeMap

private val COMPLETE = setOf("end_turn", "tool_use", "stop_sequence")
private val INPUT_COUNTS = listOf("input_tokens", "cache_creation_input_tokens", "cache_read_input_tokens")

internal class AnthropicReader : AnswerReader {
    private val blocks = TreeMap<Int, GrowingObject>()
    private val inputs = mutableMapOf<Int, StringBuilder>()
    private val text = AnswerText()
    private var usage = JsonObject(emptyMap())
    private var stop = JsonObject(emptyMap())

    override fun read(event: JsonObject): ModelEvent? =
        when (event.text("type")) {
            "message_start" -> {
                count(event.child("message"))
                null
            }

            "content_block_start" -> {
                add(event, event.child("content_block"))
            }

            "content_block_delta" -> {
                add(event, event.child("delta")?.toPiece())
            }

            "message_delta" -> {
                count(event)
                stop = event.child("delta") ?: stop
                null
            }

            "message_stop" -> {
                finished()
            }

            "error" -> {
                ModelEvent.Failed(serverErrorOf(event).toFailure())
            }

            else -> {
                null
            }
        }

    override fun atEnd(): ModelEvent? = null

    private fun add(
        event: JsonObject,
        piece: JsonObject?,
    ): ModelEvent? {
        val index = event.number("index")?.toInt() ?: 0
        piece?.text("partial_json")?.let { inputs.getOrPut(index, ::StringBuilder).append(it) }
        val block = blocks.getOrPut(index, ::GrowingObject)
        block.add(piece.orEmpty() - "partial_json")
        return if (block.text("type") == "text") text.add(index, piece?.text("text").orEmpty()) else null
    }

    // The type of a delta is not the one of its block.
    private fun JsonObject.toPiece(): JsonObject {
        val citation = this["citation"]
        val fields = this - "type" - "citation"
        return JsonObject(if (citation == null) fields else fields + ("citations" to JsonArray(listOf(citation))))
    }

    private fun count(source: JsonObject?) {
        usage = JsonObject(usage + source?.child("usage").orEmpty())
    }

    private fun finished(): ModelEvent =
        when (val reason = stop.text("stop_reason")) {
            "refusal" -> {
                val details = stop.child("stop_details")
                ModelEvent.Failed(ModelFailure.Refused(details?.text("explanation") ?: details?.text("category")))
            }

            "model_context_window_exceeded" -> {
                ModelEvent.Failed(ModelFailure.ConversationTooLong)
            }

            else -> {
                ModelEvent.Finished(answer(), isComplete = reason in COMPLETE, usage = tokens())
            }
        }

    // The server refuses an empty text in the next request.
    private fun answer(): ModelMessage.Answer {
        val raw =
            blocks
                .map { (index, block) -> block.toJson().withInput(inputs[index]) }
                .filterNot { it.text("type") == "text" && it.text("text").isNullOrEmpty() }
        val calls = blocks.filterValues { it.text("type") == "tool_use" }.map { (index, block) -> callOf(index, block) }
        return ModelMessage.Answer(text.toString(), calls, JsonArray(raw))
    }

    private fun callOf(
        index: Int,
        block: GrowingObject,
    ): ToolCall {
        val written = inputs[index]?.toString().orEmpty()
        return ToolCall(
            id = requireNotNull(block.text("id").ifEmpty { null }) { "A call without an ID" },
            name = block.text("name"),
            input = written.ifBlank { block.toJson()["input"]?.toString() ?: "{}" },
        )
    }

    // The next request must have an object, also if the model wrote no valid JSON.
    private fun JsonObject.withInput(written: CharSequence?): JsonObject {
        if (written.isNullOrBlank()) return this
        val input: JsonElement =
            written.toString().toJsonObject()
                ?: JsonObject(mapOf("INVALID_JSON" to JsonPrimitive(written.toString())))
        return with("input" to input)
    }

    private fun tokens(): TokenUsage? {
        val output = usage.number("output_tokens")
        val input = INPUT_COUNTS.mapNotNull(usage::number)
        return if (output == null || input.isEmpty()) null else TokenUsage(input = input.sum(), output = output)
    }
}
