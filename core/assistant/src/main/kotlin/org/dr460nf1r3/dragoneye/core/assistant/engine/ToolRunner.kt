package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.StepState
import org.dr460nf1r3.dragoneye.core.assistant.chat.ToolStep
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolResult
import org.dr460nf1r3.dragoneye.core.assistant.suggest.Suggestion
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.forModel
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolAnswer
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolFailure
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.Toolbox
import org.dr460nf1r3.dragoneye.core.assistant.tool.asData
import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.assistant.tool.wholeLine
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.current

/** Runs the calls of one answer at the same time. The results have the order of the calls. */
internal class ToolRunner(
    private val services: ChatServices,
    private val toolbox: Toolbox,
    private val conversation: Conversation,
    private val moments: Moments,
) {
    suspend fun run(
        run: Int,
        chat: Chat,
        calls: List<ToolCall>,
    ) {
        val turn = chat.turns.last()
        val first = turn.steps.size
        val numbered = calls.mapIndexed { index, call -> NumberedCall(first + index, call) }
        val steps = numbered.map { ToolStep(it.step, toolOf(chat, it.call)) }
        conversation.changeDuring(run) { now -> now.withLastTurn { it.copy(steps = it.steps + steps) } }
        val answers = coroutineScope { numbered.map { async { it to answerOf(run, chat, it) } }.awaitAll() }
        conversation.changeDuring(run) { now -> answers.fold(Ended(now), ::add).toChat() }
    }

    private fun toolOf(
        chat: Chat,
        call: ToolCall,
    ): ToolName? = chat.setup.tools.find { it.text == call.name }

    // Checks the access two times, because the user can lower it while the preparation asks Grafana.
    private suspend fun answerOf(
        run: Int,
        chat: Chat,
        numbered: NumberedCall,
    ): Answer =
        try {
            val call = numbered.call
            val tool = toolOf(chat, call) ?: fail(unknown(chat, call))
            val prepared = toolbox.prepare(profileFor(chat, tool), tool, call.input)
            change(run, numbered) { it.describedBy(prepared) }
            profileFor(chat, tool)
            val answer = prepared.run()
            if (answer is ToolAnswer.Read) change(run, numbered) { it.copy(state = StepState.Loaded(answer.size)) }
            Answer.Found(answer)
        } catch (failure: ToolFailure) {
            change(run, numbered) { it.copy(state = StepState.Failed(failure.reason)) }
            Answer.Failed(failure.reason)
        }

    private fun unknown(
        chat: Chat,
        call: ToolCall,
    ) = "There is no tool `${shortLine(call.name)}`. You have: ${chat.setup.tools.joinToString { it.text }}"

    private fun change(
        run: Int,
        numbered: NumberedCall,
        change: (ToolStep) -> ToolStep,
    ) = conversation.changeDuring(run) { it.withStep(numbered.step, change) }

    // The profile of this moment. The access of now also counts in an old chat.
    private suspend fun profileFor(
        chat: Chat,
        tool: ToolName,
    ): Profile {
        val profile = services.own.current()?.takeIf { it.id == chat.profile } ?: fail("The profile is not active.")
        val access =
            services.settings
                .choice(profile.id)
                .first()
                .access
        if (tool.access !in access) fail("The user lowered the access, so you cannot use this tool now.")
        return profile
    }

    private fun add(
        ended: Ended,
        answered: Pair<NumberedCall, Answer>,
    ): Ended {
        val (numbered, answer) = answered
        val call = numbered.call
        return when (answer) {
            is Answer.Failed -> {
                val content = asData(source = shortLine(call.name), text = answer.reason)
                ended.with(ToolResult(callId = call.id, content = content, isError = true))
            }

            is Answer.Found -> {
                when (val found = answer.answer) {
                    is ToolAnswer.Read -> ended.with(call, found.text)
                    is ToolAnswer.Suggested -> suggest(ended, numbered, found)
                }
            }
        }
    }

    private fun suggest(
        ended: Ended,
        numbered: NumberedCall,
        suggested: ToolAnswer.Suggested,
    ): Ended {
        val id = SuggestionId(ended.chat.suggestions().size + 1)
        val suggestion =
            Suggestion(id = id, action = suggested.action, checkedAt = moments.now(), alerts = suggested.alerts)
        val count = suggested.alerts?.let { " It matches $it alerts that fire now." }.orEmpty()
        val text =
            "Suggestion ${id.value} is visible with a button. It is NOT carried out, and only a tap of the user does " +
                "it.$count The app shows: ${suggested.action.forModel()}"
        val chat =
            ended.chat
                .withLastTurn { it.copy(suggestions = it.suggestions + suggestion) }
                .withStep(numbered.step) { it.copy(state = StepState.Suggested(id)) }
        return ended.copy(chat = chat).with(numbered.call, text)
    }

    private fun Ended.with(
        call: ToolCall,
        text: String,
    ) = with(ToolResult(callId = call.id, content = asData(source = call.name, text = text)))

    private fun Ended.with(result: ToolResult) = copy(results = results + result)

    private fun Ended.toChat() = chat.copy(messages = chat.messages + ModelMessage.Results(results))

    private data class NumberedCall(
        val step: Int,
        val call: ToolCall,
    )

    private data class Ended(
        val chat: Chat,
        val results: List<ToolResult> = emptyList(),
    )

    private sealed interface Answer {
        data class Found(
            val answer: ToolAnswer,
        ) : Answer

        data class Failed(
            val reason: String,
        ) : Answer
    }
}

private fun ToolStep.describedBy(call: PreparedCall) =
    copy(
        query = if (call.source == null) shortLine(call.query) else wholeLine(call.query),
        target = call.target,
        source = call.source,
    )
