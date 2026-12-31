package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.PROFILE
import org.dr460nf1r3.dragoneye.core.assistant.call
import org.dr460nf1r3.dragoneye.core.assistant.chat.StepState
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.core.assistant.finished
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatStopTest {
    @Test
    fun `a stop keeps the text that arrived, and the model hears of it with the next question`() =
        runTest {
            val bench = AssistantBench(this)
            bench.model.answers {
                flow {
                    emit(ModelEvent.TextAdded("The disk"))
                    awaitCancellation()
                }
            }
            bench.model.answers(finished("As I said."))
            bench.ask()

            bench.run { stop() }

            assertFalse(bench.engine.state.value.isRunning)
            assertEquals("The disk" to TurnEnd.Stopped, bench.turn.answer to bench.turn.end)
            assertEquals(
                TurnEnd.Stopped,
                bench.chats
                    .chats(PROFILE.id)
                    .first()
                    .single()
                    .turns
                    .single()
                    .end,
            )

            bench.ask("Go on")
            val question =
                bench.model.requests
                    .last()
                    .messages
                    .last() as ModelMessage.User
            assertTrue(question.text, "The user saw this part: The disk\n" in question.text)
        }

    /** A server refuses a history with a call that has no result. */
    @Test
    fun `a stop during a tool gives its call a result`() =
        runTest {
            val bench = AssistantBench(this)
            val late = CompletableDeferred<Unit>()
            bench.panels.whileReading = { late.await() }
            bench.model.answers(finished("", call(ToolName.FIND_DASHBOARDS, """{"uid": "nodes"}""")))
            bench.model.answers(finished("Fine."))
            bench.ask()
            assertEquals(
                StepState.Running,
                bench.turn.steps
                    .single()
                    .state,
            )

            bench.run { stop() }
            bench.run { late.complete(Unit) }

            assertEquals(
                StepState.Stopped,
                bench.turn.steps
                    .single()
                    .state,
            )
            val result = (bench.chat.messages.last() as ModelMessage.Results).results.single()
            assertEquals("find_dashboards" to true, result.callId to result.isError)

            bench.run { tryAgain() }
            assertEquals("Fine." to TurnEnd.Completed, bench.turn.answer to bench.turn.end)
        }

    /** The tools already ran, and their results are still in the chat. */
    @Test
    fun `after a broken connection, only the last request goes out again`() =
        runTest {
            val bench = AssistantBench(this)
            bench.model.answers(finished("", call(ToolName.LIST_ALERTS)))
            bench.model.answers(ModelEvent.TextAdded("Half"))
            bench.model.answers(ModelEvent.Failed(ModelFailure.LimitReached(retryAfterSeconds = 20)))
            bench.model.answers(finished("Fine."))

            bench.ask()
            assertEquals(TurnEnd.Failed(ModelFailure.Interrupted) to "Half", bench.turn.end to bench.turn.answer)
            bench.run { continueAnswer() }
            assertEquals(2, bench.model.requests.size)

            bench.run { tryAgain() }
            assertEquals(TurnEnd.Failed(ModelFailure.LimitReached(retryAfterSeconds = 20)), bench.turn.end)
            bench.run { tryAgain() }

            assertEquals("Fine." to TurnEnd.Completed, bench.turn.answer to bench.turn.end)
            val repeated = bench.model.requests.takeLast(3)
            assertEquals(1, repeated.distinctBy { it.messages }.size)
            assertEquals(1, bench.turn.steps.size)
        }

    /** The process ended during a write, so nobody knows its result. */
    @Test
    fun `a kept chat from a stopped process goes on without an open end`() =
        runTest {
            val bench = AssistantBench(this)
            bench.suggest(ToolName.SUGGEST_SAVED_QUERY, SAVED_QUERY)
            val kept =
                bench.chat.withLastTurn { turn ->
                    turn.copy(
                        end = null,
                        suggestions = turn.suggestions.map { it.copy(status = SuggestionStatus.Running) },
                    )
                }

            bench.run { startNew() }
            assertNull(bench.engine.state.value.chat)
            bench.run { open(kept) }

            assertEquals(TurnEnd.Stopped, bench.turn.end)
            assertEquals(SuggestionStatus.Failed(), bench.suggestion.status)
            assertEquals(kept.messages, bench.chat.messages)

            bench.ask("And now?")
            assertEquals(kept.id to 2, bench.chat.id to bench.chat.turns.size)
        }

    private companion object {
        const val SAVED_QUERY = """{"name": "Up", "expression": "up", "language": "PROMQL"}"""
    }
}
