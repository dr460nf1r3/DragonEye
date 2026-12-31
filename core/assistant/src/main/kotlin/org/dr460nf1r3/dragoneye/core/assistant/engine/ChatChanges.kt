package org.dr460nf1r3.dragoneye.core.assistant.engine

import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatTurn
import org.dr460nf1r3.dragoneye.core.assistant.chat.StepState
import org.dr460nf1r3.dragoneye.core.assistant.chat.ToolStep
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.TokenUsage
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolResult
import org.dr460nf1r3.dragoneye.core.assistant.suggest.Suggestion
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.assistant.tool.POSSIBLE_EFFECT
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName

internal const val STOPPED = "The user stopped this before the result was there."

internal fun Chat.withLastTurn(change: (ChatTurn) -> ChatTurn): Chat =
    copy(turns = turns.dropLast(1) + turns.takeLast(1).map(change))

internal fun Chat.withStep(
    id: Int,
    change: (ToolStep) -> ToolStep,
): Chat = withLastTurn { turn -> turn.copy(steps = turn.steps.map { if (it.id == id) change(it) else it }) }

internal fun Chat.withSuggestion(
    id: SuggestionId,
    change: (Suggestion) -> Suggestion,
): Chat =
    copy(
        turns =
            turns.map { turn ->
                turn.copy(suggestions = turn.suggestions.map { if (it.id == id) change(it) else it })
            },
    )

internal fun Chat.suggestion(id: SuggestionId): Suggestion? = suggestions().find { it.id == id }

internal fun Chat.suggestions(): List<Suggestion> = turns.flatMap { it.suggestions }

internal fun Chat.withUsage(added: TokenUsage?): Chat {
    if (added == null) return this
    val before = usage ?: TokenUsage(input = 0, output = 0)
    return copy(usage = TokenUsage(input = before.input + added.input, output = before.output + added.output))
}

/**
 * The chat after a stop. Each call of the model needs a result, because a server refuses the next request without it.
 * The part of an answer that arrived is only in the turn.
 */
internal fun Chat.stopped(): Chat {
    val calls = (messages.lastOrNull() as? ModelMessage.Answer)?.calls.orEmpty()
    val results = calls.map { ToolResult(callId = it.id, content = it.stopText(), isError = true) }
    val settled = if (results.isEmpty()) this else copy(messages = messages + ModelMessage.Results(results))
    return settled.withLastTurn { turn ->
        turn.copy(
            steps = turn.steps.map { if (it.state == StepState.Running) it.copy(state = StepState.Stopped) else it },
            end = turn.end ?: TurnEnd.Stopped,
        )
    }
}

private fun ToolCall.stopText() = if (name == ToolName.QUERY_DATA_SOURCE.text) "$STOPPED $POSSIBLE_EFFECT" else STOPPED

/** A kept chat after the end of its process. Nobody knows if a write that ran then had an effect. */
internal fun Chat.reopened(): Chat {
    val settled =
        turns.map { turn ->
            val suggestions =
                turn.suggestions.map {
                    if (it.status == SuggestionStatus.Running) it.copy(status = SuggestionStatus.Failed()) else it
                }
            turn.copy(suggestions = suggestions)
        }
    return copy(turns = settled).stopped()
}
