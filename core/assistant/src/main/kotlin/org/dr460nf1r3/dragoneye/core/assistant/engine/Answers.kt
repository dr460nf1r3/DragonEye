package org.dr460nf1r3.dragoneye.core.assistant.engine

import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatTurn
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.assistant.prompt.questionText
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.Toolbox
import org.dr460nf1r3.dragoneye.core.model.current

private const val CONTINUE = "Continue your answer where it stopped."

/** Starts and continues the answers of a chat. */
internal class Answers(
    private val services: ChatServices,
    private val start: ChatStart,
    private val loop: AnswerLoop,
    private val conversation: Conversation,
    private val moments: Moments,
) {
    /** The model gets the [order] for the access of the chat, and the user sees the [question]. */
    suspend fun ask(
        run: Int,
        question: String,
        context: ScreenContext,
        order: (Access) -> String = { question },
    ) = whileOwned(run) {
        when (val ready = chatFor(question)) {
            is ChatStart.Start.Refused -> {
                conversation.end(run, ready.problem, question)
            }

            is ChatStart.Start.Ready -> {
                conversation.start(run, ready.chat)
                conversation.changeDuring(run) { it.asked(question, context, order(ready.chat.setup.access)) }
                answer(run)
            }
        }
    }

    /** Repeats the last request. The results of the tools are already in the chat. */
    suspend fun tryAgain(run: Int) =
        whileOwned(run) {
            conversation.changeDuring(run) { now -> now.withLastTurn { it.copy(partial = "", end = null) } }
            answer(run)
        }

    /** The model gets another set of rounds. It must not get its own answer as the last message. */
    suspend fun continueAnswer(run: Int) =
        whileOwned(run) {
            conversation.changeDuring(run) { now ->
                val isAnswered = now.messages.lastOrNull() is ModelMessage.Answer
                val messages = if (isAnswered) now.messages + ModelMessage.User(CONTINUE) else now.messages
                now.copy(messages = messages).withLastTurn { it.copy(partial = "", end = null) }
            }
            answer(run)
        }

    // The chat of the screen, or a new one.
    private suspend fun chatFor(question: String): ChatStart.Start {
        val chat = conversation.state.value.chat
        val profile = services.own.current()
        return when {
            profile == null -> ChatStart.Start.Refused(ChatProblem.NO_PROFILE)
            chat == null -> start.chatFor(profile, question)
            else -> start.check(chat)
        }
    }

    private fun Chat.asked(
        question: String,
        context: ScreenContext,
        order: String,
    ): Chat {
        val known = turns.map { it.context }.lastOrNull { it != ScreenContext.Nothing }
        val new = if (context == known) ScreenContext.Nothing else context
        val message =
            ModelMessage.User(questionText(question = order, context = new, notes = news(), moments = moments))
        val told = withNewsTold()
        return told.copy(messages = messages + message, turns = told.turns + ChatTurn(question, new))
    }

    private suspend fun answer(run: Int) {
        conversation.save()
        val problem = loop.run(run)
        if (problem != null) conversation.changeDuring(run, Chat::stopped)
        conversation.end(run, problem)
        conversation.save()
    }

    private suspend fun whileOwned(
        run: Int,
        work: suspend () -> Unit,
    ) {
        val profile = services.own.current()
        services.own.whileOwned(profile?.id, work) ?: conversation.close(run)
    }
}

/** All parts that answer in a chat with these [rules]. */
internal fun answersOf(
    services: ChatServices,
    toolbox: Toolbox,
    conversation: Conversation,
    moments: Moments,
    rules: ChatRules = ChatRules(),
): Answers {
    val start = ChatStart(services = services, toolbox = toolbox, moments = moments, rules = rules)
    val tools =
        ToolRunner(
            services = services,
            toolbox = toolbox,
            conversation = conversation,
            moments = moments,
            hasVerdict = ToolName.GIVE_VERDICT in rules.extraTools,
        )
    val loop =
        AnswerLoop(
            services = services,
            start = start,
            tools = tools,
            conversation = conversation,
            rounds = rules.rounds,
        )
    return Answers(
        services = services,
        start = start,
        loop = loop,
        conversation = conversation,
        moments = moments,
    )
}
