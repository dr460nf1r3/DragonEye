package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.TokenUsage
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall
import java.util.TreeMap

internal class ResponsesReader : AnswerReader {
    private val items = TreeMap<Int, JsonObject>()
    private val text = AnswerText()

    override fun read(event: JsonObject): ModelEvent? =
        when (event.text("type")) {
            "response.output_text.delta" -> {
                text.add(event.place(), event.text("delta").orEmpty())
            }

            "response.output_item.done" -> {
                event.child("item")?.let { items[event.place()] = it }
                null
            }

            "response.completed", "response.incomplete" -> {
                finished(event.child("response") ?: event)
            }

            "response.failed" -> {
                ModelEvent.Failed(serverErrorOf(event.child("response") ?: event).toFailure())
            }

            "error" -> {
                ModelEvent.Failed(serverErrorOf(event).toFailure())
            }

            else -> {
                null
            }
        }

    override fun atEnd(): ModelEvent? = null

    private fun JsonObject.place(): Int = number("output_index")?.toInt() ?: 0

    private fun finished(response: JsonObject): ModelEvent {
        val output = response.children("output").ifEmpty { items.values.toList() }
        val content = output.filter { it.text("type") == "message" }.flatMap { it.children("content") }
        val refusal = content.firstNotNullOfOrNull { it.text("refusal") }
        val limit = response.child("incomplete_details")?.text("reason")
        return if (refusal != null || limit == "content_filter") {
            ModelEvent.Failed(ModelFailure.Refused(refusal))
        } else {
            ModelEvent.Finished(
                answer =
                    ModelMessage.Answer(
                        text = text.toString().ifEmpty { content.mapNotNull { it.text("text") }.joinToString("\n\n") },
                        calls = output.filter { it.text("type") == "function_call" }.map(::callOf),
                        raw = JsonArray(output),
                    ),
                isComplete = response.text("status") != "incomplete",
                usage = response.child("usage")?.let(::tokensOf),
            )
        }
    }

    private fun callOf(item: JsonObject) =
        ToolCall(
            id = requireNotNull(item.text("call_id")) { "A call without an ID" },
            name = item.text("name").orEmpty(),
            input = item.text("arguments").orEmpty(),
        )

    private fun tokensOf(usage: JsonObject): TokenUsage? {
        val input = usage.number("input_tokens")
        val output = usage.number("output_tokens")
        return if (input == null || output == null) null else TokenUsage(input, output)
    }
}
