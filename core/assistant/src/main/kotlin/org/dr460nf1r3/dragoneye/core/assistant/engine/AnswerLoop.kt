package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.onEach
import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelRequest

/** Asks the model, runs its tools and gives it the results, until it has no more calls. */
internal class AnswerLoop(
    private val services: ChatServices,
    private val start: ChatStart,
    private val tools: ToolRunner,
    private val conversation: Conversation,
    private val rounds: Int = AssistantLimits.TOOL_ROUNDS,
) {
    /** Null if the answer ended. */
    suspend fun run(run: Int): ChatProblem? {
        var round = Round.CALLED
        var problem: ChatProblem? = null
        var count = 0
        while (round == Round.CALLED && problem == null && count < rounds) {
            val chat = conversation.state.value.chat
            when (val request = chat?.let { start.requestFor(it) }) {
                is ChatStart.Request.Ready -> round = roundOf(run, chat, request.request)
                is ChatStart.Request.Refused -> problem = request.problem
                null -> problem = ChatProblem.NO_PROFILE
            }
            conversation.save()
            count++
        }
        if (round == Round.CALLED && problem == null) end(run, TurnEnd.LimitReached)
        return problem
    }

    private suspend fun roundOf(
        run: Int,
        chat: Chat,
        request: ModelRequest,
    ): Round {
        val event = receive(run, request)
        val calls = (event as? ModelEvent.Finished)?.run { answer.calls }.orEmpty()
        when {
            event !is ModelEvent.Finished -> {
                end(run, TurnEnd.Failed((event as? ModelEvent.Failed)?.failure ?: ModelFailure.Interrupted))
            }

            !event.isComplete -> {
                cut(run, event)
            }

            calls.isEmpty() -> {
                add(run, event)
                end(run, TurnEnd.Completed)
            }

            else -> {
                add(run, event)
                tools.run(run, chat, calls)
                return Round.CALLED
            }
        }
        return Round.ENDED
    }

    // The last event. Null if the flow ends without one, because the connection broke.
    private suspend fun receive(
        run: Int,
        request: ModelRequest,
    ): ModelEvent? =
        services.models
            .answer(request)
            .onEach { show(run, it) }
            .firstOrNull { it !is ModelEvent.TextAdded }

    private fun show(
        run: Int,
        event: ModelEvent,
    ) {
        if (event is ModelEvent.TextAdded) {
            conversation.changeDuring(run) { now -> now.withLastTurn { it.copy(partial = it.partial + event.text) } }
        }
    }

    private fun add(
        run: Int,
        event: ModelEvent.Finished,
    ) {
        conversation.changeDuring(run) { now ->
            now
                .copy(messages = now.messages + event.answer)
                .withUsage(event.usage)
                .withLastTurn { it.copy(texts = it.texts + event.answer.text, partial = "") }
        }
    }

    // A call that is cut can have half of its input. It must not run, and the history must not have it.
    private fun cut(
        run: Int,
        event: ModelEvent.Finished,
    ) {
        if (event.answer.calls.isEmpty()) {
            add(run, event)
        } else {
            conversation.changeDuring(run) { it.withUsage(event.usage) }
        }
        end(run, TurnEnd.Incomplete)
    }

    private fun end(
        run: Int,
        end: TurnEnd,
    ) = conversation.changeDuring(run) { now -> now.withLastTurn { it.copy(end = end) } }

    /** The model waits for the results of its calls only after [CALLED], and the chat has them then. */
    private enum class Round { CALLED, ENDED }
}
