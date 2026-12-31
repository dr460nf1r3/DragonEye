package org.dr460nf1r3.dragoneye.core.assistant

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.assistant.model.ConnectionCheck
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelClient
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelList
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelRequest
import org.dr460nf1r3.dragoneye.core.assistant.model.TokenUsage
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName

/** A model that gives one answer after the other. It gives the last one again if the test has no other. */
internal class ScriptedModel : ModelClient {
    val requests = mutableListOf<ModelRequest>()
    private val answers = ArrayDeque<(ModelRequest) -> Flow<ModelEvent>>()

    private var isLastUsed = false

    fun answers(answer: (ModelRequest) -> Flow<ModelEvent>) {
        if (isLastUsed) answers.clear()
        isLastUsed = false
        answers += answer
    }

    fun answers(vararg events: ModelEvent) = answers { flowOf(*events) }

    /** Asks for the tools and then says that it is done. */
    fun calls(vararg calls: ToolCall) {
        answers(finished("", *calls))
        answers(finished("Done."))
    }

    override fun answer(request: ModelRequest): Flow<ModelEvent> =
        flow {
            requests += request
            isLastUsed = answers.size == 1
            val next = if (isLastUsed) answers.first() else answers.removeFirst()
            emitAll(next(request))
        }

    override suspend fun models(connection: ModelConnection): ModelList = ModelList.Known(listOf(connection.model))

    override suspend fun check(connection: ModelConnection): ConnectionCheck = ConnectionCheck.Works(connection)
}

internal fun finished(
    text: String,
    vararg calls: ToolCall,
    isComplete: Boolean = true,
) = ModelEvent.Finished(
    answer = ModelMessage.Answer(text, calls.toList(), raw = JsonPrimitive("raw $text")),
    isComplete = isComplete,
    usage = TokenUsage(input = 100, output = 10),
)

internal fun call(
    tool: ToolName,
    input: String = "{}",
    id: String = tool.text,
) = ToolCall(id = id, name = tool.text, input = input)
