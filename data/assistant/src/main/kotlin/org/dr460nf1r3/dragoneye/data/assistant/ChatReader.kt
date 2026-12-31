package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.TokenUsage

private const val CONTENT = "content"
private const val CALLS = "tool_calls"
private val COMPLETE = setOf("stop", CALLS, "function_call")

/** Each event adds to one message. The last events have no part of it, so the answer only ends with the stream. */
internal class ChatReader : AnswerReader {
    private val message = GrowingObject()
    private val calls = mutableListOf<ChatCall>()
    private val text = AnswerText()
    private var reason: String? = null
    private var usage: TokenUsage? = null

    override fun read(event: JsonObject): ModelEvent? {
        val error = event["error"]
        return if (error == null || error is JsonNull) {
            usage = event.child("usage")?.let(::tokensOf) ?: usage
            event.children("choices").firstOrNull()?.let(::add)
        } else {
            ModelEvent.Failed(serverErrorOf(event).toFailure())
        }
    }

    private fun add(choice: JsonObject): ModelEvent? {
        reason = choice.text("finish_reason") ?: reason
        val delta = choice.child("delta") ?: return null
        message.add(delta - "role" - CALLS)
        delta.children(CALLS).forEach(::addCall)
        return text.add(part = 0, added = delta.text(CONTENT).orEmpty())
    }

    override fun atEnd(): ModelEvent? {
        val refusal = message.text("refusal").ifEmpty { null }
        return when {
            reason == null -> null
            refusal != null || reason == "content_filter" -> ModelEvent.Failed(ModelFailure.Refused(refusal))
            else -> ModelEvent.Finished(answer(), isComplete = reason in COMPLETE, usage = usage)
        }
    }

    // Some servers give no index. A piece with a new ID is then the next call.
    private fun addCall(piece: JsonObject) {
        val index = piece.number("index")?.toInt()
        val id = piece.text("id").orEmpty()
        val isNext =
            if (index == null) {
                id.isNotEmpty() && calls.lastOrNull()?.id != id
            } else {
                calls.none { it.index == index }
            }
        if (isNext || calls.isEmpty()) calls += ChatCall(index)
        val call = if (index == null) calls.last() else calls.first { it.index == index }
        call.add(piece)
    }

    private fun answer(): ModelMessage.Answer {
        val words = text.toString()
        val content = if (words.isEmpty() && calls.isNotEmpty()) JsonNull else JsonPrimitive(words)
        val whole = message.toJson().with("role" to JsonPrimitive("assistant"), CONTENT to content)
        val raw = if (calls.isEmpty()) whole else whole.with(CALLS to JsonArray(calls.map { it.toJson() }))
        return ModelMessage.Answer(words, calls.map { it.toCall() }, raw)
    }

    private fun tokensOf(usage: JsonObject): TokenUsage? {
        val input = usage.number("prompt_tokens")
        val output = usage.number("completion_tokens")
        return if (input == null || output == null) null else TokenUsage(input, output)
    }
}
