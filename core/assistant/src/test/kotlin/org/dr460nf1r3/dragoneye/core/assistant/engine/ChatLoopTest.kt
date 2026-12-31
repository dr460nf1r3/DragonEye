package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.PROFILE
import org.dr460nf1r3.dragoneye.core.assistant.alert
import org.dr460nf1r3.dragoneye.core.assistant.call
import org.dr460nf1r3.dragoneye.core.assistant.chat.StepState
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.core.assistant.finished
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.TokenUsage
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatLoopTest {
    @Test
    fun `shows the text while it arrives, and the whole answer at the end`() =
        runTest {
            val bench = AssistantBench(this)
            val rest = CompletableDeferred<Unit>()
            bench.model.answers {
                flow {
                    emit(ModelEvent.TextAdded("The disk "))
                    rest.await()
                    emit(ModelEvent.TextAdded("is full."))
                    emit(finished("The disk is full."))
                }
            }

            bench.ask("What is wrong?")
            assertEquals("The disk ", bench.turn.answer)
            assertTrue(bench.engine.state.value.isRunning)
            bench.ask("A question that must wait")

            bench.run { rest.complete(Unit) }

            assertFalse(bench.engine.state.value.isRunning)
            assertEquals("The disk is full." to TurnEnd.Completed, bench.turn.answer to bench.turn.end)
            assertEquals(listOf("What is wrong?"), bench.chat.turns.map { it.question })
            assertEquals("What is wrong?" to TokenUsage(input = 100, output = 10), bench.chat.title to bench.chat.usage)
            assertEquals(listOf(bench.chat), bench.chats.chats(PROFILE.id).first())
        }

    /** The query waits for the alerts, so one after the other would never end. */
    @Test
    fun `runs all calls of an answer at the same time and gives all results in one message`() =
        runTest {
            val bench = AssistantBench(this)
            bench.alerts.alerts += alert("DiskFull")
            val historyAsked = CompletableDeferred<Unit>()
            bench.panels.whileReading = { historyAsked.await() }
            val empty = bench.history.answer
            bench.history.answer = { query ->
                historyAsked.complete(Unit)
                empty(query)
            }
            val calls =
                listOf(
                    call(ToolName.FIND_DASHBOARDS, """{"uid": "nodes"}""", id = "1"),
                    call(ToolName.ALERT_HISTORY, id = "2"),
                    call(ToolName.LIST_ALERTS, id = "3"),
                )
            bench.model.calls(*calls.toTypedArray())

            bench.ask()

            val results = (bench.chat.messages[2] as ModelMessage.Results).results
            assertEquals(listOf("1", "2", "3"), results.map { it.callId })
            assertTrue(results.none { it.isError })
            assertTrue(results.last().content, "DiskFull" in results.last().content)
            assertEquals(4, bench.chat.messages.size)
            val step = bench.turn.steps.last()
            assertEquals(ToolName.LIST_ALERTS to StepTarget.Alerts(), step.tool to step.target)
            assertEquals(StepState.Loaded(ResultSize(1, ResultSize.Unit.ALERTS)), step.state)
        }

    /** A server refuses a request whose history differs from the one before. */
    @Test
    fun `each request begins with the messages of the one before`() =
        runTest {
            val bench = AssistantBench(this)
            bench.model.answers(finished("I look.", call(ToolName.LIST_ALERTS)))
            bench.model.answers(finished("And the silences.", call(ToolName.LIST_SILENCES)))
            bench.model.answers(finished("All is well."))

            bench.ask("First")
            bench.ask("Second")

            val messages = bench.model.requests.map { it.messages }
            assertEquals(listOf(1, 3, 5, 7), messages.map { it.size })
            messages.zipWithNext().forEach { (one, next) -> assertEquals(one, next.take(one.size)) }
            assertEquals(
                1,
                bench.model.requests
                    .distinctBy { it.prompt to it.tools }
                    .size,
            )
            assertEquals("raw I look.", (messages[1][1] as ModelMessage.Answer).raw.toString().trim('"'))
        }

    @Test
    fun `a call that cannot work gives an error to the model, and the answer goes on`() =
        runTest {
            val bench = AssistantBench(this)
            bench.alerts.error = StackError.Forbidden("Viewer")
            bench.model.calls(
                ToolCall(id = "unknown", name = "open_shell", input = "{}"),
                call(ToolName.QUERY_METRICS, """{"expression": 5, "speed": "fast"}""", id = "invalid"),
                call(ToolName.QUERY_METRICS, "no JSON", id = "broken"),
                call(ToolName.LIST_ALERTS, id = "refused"),
            )

            bench.ask()

            val results = (bench.chat.messages[2] as ModelMessage.Results).results.associateBy { it.callId }
            assertTrue(results.values.all { it.isError })
            assertTrue("There is no tool `open_shell`" in results.getValue("unknown").content)
            assertTrue("does not match the schema" in results.getValue("invalid").content)
            assertTrue("does not match the schema" in results.getValue("broken").content)
            assertTrue("no permission" in results.getValue("refused").content)
            assertEquals(
                listOf(null, ToolName.QUERY_METRICS),
                bench.turn.steps
                    .take(2)
                    .map { it.tool },
            )
            assertTrue(bench.turn.steps.all { it.state is StepState.Failed })
            assertEquals(TurnEnd.Completed, bench.turn.end)
        }

    @Test
    fun `stops after the last round of tools until the user continues`() =
        runTest {
            val bench = AssistantBench(this)
            bench.model.answers(finished("", call(ToolName.LIST_ALERTS)))

            bench.ask()
            assertEquals(TurnEnd.LimitReached, bench.turn.end)
            assertEquals(AssistantLimits.TOOL_ROUNDS, bench.model.requests.size)

            bench.run { tryAgain() }
            assertEquals(AssistantLimits.TOOL_ROUNDS, bench.model.requests.size)

            bench.model.answers(finished("Found it."))
            bench.run { continueAnswer() }

            assertEquals(TurnEnd.Completed to "Found it.", bench.turn.end to bench.turn.answer)
            assertEquals(1, bench.chat.turns.size)
        }

    /** The end of the text could be in the middle of an input. */
    @Test
    fun `the calls of an answer that is cut do not run`() =
        runTest {
            val bench = AssistantBench(this)
            bench.model.answers(finished("I look.", call(ToolName.LIST_ALERTS), isComplete = false))
            bench.model.answers(finished("Half of", isComplete = false))
            bench.model.answers(finished(" the answer."))

            bench.ask()
            assertEquals(TurnEnd.Incomplete to 1, bench.turn.end to bench.chat.messages.size)
            assertEquals(emptyList<Any>(), bench.turn.steps)

            bench.run { continueAnswer() }
            assertEquals(TurnEnd.Incomplete, bench.turn.end)
            bench.run { continueAnswer() }

            assertEquals(TurnEnd.Completed, bench.turn.end)
            val last = bench.model.requests.last()
            assertTrue(last.messages.last() is ModelMessage.User)
            assertEquals(listOf("Half of", " the answer."), bench.turn.texts)
        }

    @Test
    fun `a failure of the file stops no answer`() =
        runTest {
            val bench = AssistantBench(this)
            bench.chats.error = StackError.StorageFailed
            bench.model.answers(finished("Fine."))

            bench.ask()

            assertEquals("Fine." to TurnEnd.Completed, bench.turn.answer to bench.turn.end)
        }

    @Test
    fun `another profile stops the answer and closes the chat`() =
        runTest {
            val bench = AssistantBench(this)
            val other = PROFILE.copy(id = ProfileId("work"))
            assertEquals(Outcome.Success(Unit), bench.profiles.save(other))
            var isStopped = false
            bench.model.answers {
                flow {
                    try {
                        awaitCancellation()
                    } finally {
                        isStopped = true
                    }
                }
            }
            bench.ask()

            bench.profiles.activate(other.id)
            bench.run { }

            assertTrue(isStopped)
            assertEquals(ChatState(problem = ChatProblem.NO_PROFILE), bench.engine.state.value)

            bench.ask()
            assertEquals(1, bench.model.requests.size)
            assertEquals(ChatState(problem = ChatProblem.NO_PROFILE), bench.engine.state.value)
        }
}
