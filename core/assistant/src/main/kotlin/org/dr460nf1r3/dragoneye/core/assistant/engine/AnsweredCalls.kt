package org.dr460nf1r3.dragoneye.core.assistant.engine

import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolResult
import org.dr460nf1r3.dragoneye.core.assistant.tool.asData
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.notify.Verdict

internal const val NO_VERDICT = "The investigation has its verdict, and it cannot change. Write a text instead."

internal const val NO_CAUSE =
    "An investigation can note a cause only together with its verdict or after it, and not with the verdict NOT_CLEAR."

/** The [chat] with what the calls of one answer added to it, and their [results] for the model. */
internal data class AnsweredCalls(
    val chat: Chat,
    val results: List<ToolResult> = emptyList(),
)

internal fun AnsweredCalls.with(
    call: ToolCall,
    text: String,
): AnsweredCalls = with(ToolResult(callId = call.id, content = asData(source = call.name, text = text)))

internal fun AnsweredCalls.withError(
    call: ToolCall,
    reason: String,
): AnsweredCalls =
    with(ToolResult(call.id, content = asData(source = shortLine(call.name), text = reason), isError = true))

/** Only the first [verdict] counts. */
internal fun AnsweredCalls.judgedBy(
    call: ToolCall,
    verdict: Verdict,
): AnsweredCalls {
    val turn = chat.turns.last()
    return if (turn.verdict == null) {
        copy(chat = chat.withLastTurn { it.copy(verdict = verdict) })
            .with(call, "The notification shows the verdict. Now write the answer for the screen.")
    } else {
        withError(call, NO_VERDICT)
    }
}

internal fun AnsweredCalls.toChat(): Chat = chat.copy(messages = chat.messages + ModelMessage.Results(results))

private fun AnsweredCalls.with(result: ToolResult) = copy(results = results + result)
