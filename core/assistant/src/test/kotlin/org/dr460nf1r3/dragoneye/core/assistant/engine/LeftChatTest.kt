package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.PROFILE
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.core.assistant.finished
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test

/** The user leaves a chat while something of it still runs. */
@OptIn(ExperimentalCoroutinesApi::class)
class LeftChatTest {
    @Test
    fun `a chat that the user leaves during an answer is kept with its part of the answer`() =
        runTest {
            val bench = benchWithFirst()
            val first = bench.kept().single()

            bench.answersHalf()
            bench.ask("The second")
            bench.run { open(first) }
            assertEquals(listOf("The second", "The first"), bench.kept().map { it.title })
            assertEquals("Half" to TurnEnd.Stopped, bench.lastTurn("The second"))

            bench.ask("The third")
            bench.run { startNew() }
            assertEquals("Half" to TurnEnd.Stopped, bench.lastTurn("The first"))
        }

    /** The save after the question still runs when the user leaves. */
    @Test
    fun `a slow store does not lose the chat that the user left`() =
        runTest {
            val bench = AssistantBench(this)
            val written = CompletableDeferred<Unit>()
            bench.model.answers {
                flow {
                    bench.chats.whileSaving = { written.await() }
                    emit(ModelEvent.TextAdded("Half"))
                    emit(finished("Half"))
                }
            }
            bench.ask()

            bench.run { startNew() }
            bench.run { written.complete(Unit) }

            assertEquals("Half" to TurnEnd.Completed, bench.lastTurn("What is wrong?"))
        }

    @Test
    fun `the end of the screen does not lose the chat that was stopped before it`() =
        runTest {
            val bench = AssistantBench(this)
            val screen = CoroutineScope(backgroundScope.coroutineContext + Job())
            val engine = bench.engineIn(screen)
            bench.answersHalf()
            engine.ask("The second")
            bench.run { }

            engine.stop()
            screen.cancel()
            bench.run { }

            assertEquals("Half" to TurnEnd.Stopped, bench.lastTurn("The second"))
        }

    /** The main thread of the phone starts the save at once, so this scope does too. */
    @Test
    fun `a chat that the user deleted does not come back`() =
        runTest {
            val bench = AssistantBench(this)
            val screen = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler))
            val engine = bench.engineIn(screen)
            bench.model.answers(finished("Fine."))
            engine.ask("Fine?")
            bench.run { }
            assertEquals(1, bench.kept().size)

            bench.chats.deleteAll(PROFILE.id)
            engine.startNew()
            bench.run { }
            assertEquals(emptyList<Chat>(), bench.kept())

            bench.answersHalf()
            engine.ask("And now?")
            bench.run { }
            bench.chats.delete(PROFILE.id, bench.kept().single().id)
            engine.startNew()
            bench.run { }
            assertEquals(emptyList<Chat>(), bench.kept())
        }

    /** The deletion comes after the app decided to save. */
    @Test
    fun `a chat that the user deletes during a slow write does not come back`() =
        runTest {
            val bench = AssistantBench(this)
            val written = CompletableDeferred<Unit>()
            bench.answersHalf()
            bench.ask()
            bench.chats.whileSaving = { written.await() }

            bench.run { startNew() }
            bench.chats.delete(PROFILE.id, bench.kept().single().id)
            bench.run { written.complete(Unit) }

            assertEquals(emptyList<Chat>(), bench.kept())
        }

    @Test
    fun `a chat whose first save failed is kept with the next one`() =
        runTest {
            val bench = AssistantBench(this)
            bench.model.answers {
                flow {
                    assertEquals(emptyList<Chat>(), bench.kept())
                    bench.chats.error = null
                    emit(finished("Fine."))
                }
            }
            bench.chats.error = StackError.StorageFailed

            bench.ask()

            assertEquals("Fine." to TurnEnd.Completed, bench.lastTurn("What is wrong?"))
        }

    /** The list has the chat as it was at its last save. */
    @Test
    fun `the chat of the screen stays as it is if the user opens it again`() =
        runTest {
            val bench = AssistantBench(this)
            bench.answersHalf()
            bench.ask()

            val listed = bench.kept().single()
            bench.run { open(listed) }
            assertEquals("Half", bench.turn.answer)

            bench.run { stop() }
            assertEquals("Half" to TurnEnd.Stopped, bench.lastTurn("What is wrong?"))
        }

    @Test
    fun `reading an old chat does not move it to the top`() =
        runTest {
            val bench = benchWithFirst()
            val first = bench.kept().single()
            bench.ask("The second")

            bench.run { open(first) }
            bench.run { startNew() }

            assertEquals(listOf("The second", "The first"), bench.kept().map { it.title })
        }

    private fun TestScope.benchWithFirst() =
        AssistantBench(this).also { bench ->
            bench.model.answers(finished("Fine."))
            bench.ask("The first")
            bench.run { startNew() }
        }

    private fun AssistantBench.answersHalf() =
        model.answers {
            flow {
                emit(ModelEvent.TextAdded("Half"))
                awaitCancellation()
            }
        }

    private suspend fun AssistantBench.kept(): List<Chat> = chats.chats(PROFILE.id).first()

    private suspend fun AssistantBench.lastTurn(title: String) =
        kept()
            .single { it.title == title }
            .turns
            .last()
            .run { answer to end }
}
