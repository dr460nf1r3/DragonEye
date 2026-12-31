package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatProblem
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.assistant.CLOUD
import org.dr460nf1r3.dragoneye.feature.assistant.LOCAL
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.sampleChat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val QUESTION = "Why is the disk full?"
private const val ANSWERED = "The backups are too large."
private val LINKS = ChatLinks(onOpen = {}, onChange = { _, _ -> }, onSettings = {}, onSignIn = {})

@RunWith(RobolectricTestRunner::class)
class ChatViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val home = SAMPLE_PROFILE.id
    private val bench = ChatBench()
    private val ChatViewModel.shown get() = state.value
    private val ChatViewModel.text get() = questions.draft.text.toString()
    private val ChatViewModel.turn get() = shown.turns.last().turn
    private val ChatViewModel.status get() = turn.suggestions.single().status

    @Test
    fun `a question goes out with the screen and its answer has the tokens`() =
        runTest {
            val viewModel = chat()
            viewModel.look(CONTEXT)
            assertEquals(CONTEXT, viewModel.shown.context)

            viewModel.sendWithAnswer()

            assertEquals("", viewModel.text)
            assertEquals(QUESTION to CONTEXT, viewModel.turn.question to viewModel.turn.context)
            assertEquals(ANSWERED, viewModel.turn.answer)
            assertEquals(USAGE, viewModel.shown.tokens)
            assertTrue(bench.sent, "5 active alerts" in bench.sent)
            assertEquals("The model knows the screen", ScreenContext.Nothing, viewModel.shown.context)
        }

    @Test
    fun `the field keeps a text that cannot go out`() =
        runTest {
            val viewModel = chat()
            viewModel.send("  ")
            bench.network.change(NetworkState.NONE)
            assertTrue(viewModel.shown.isOffline)
            viewModel.send(QUESTION)
            assertEquals(QUESTION, viewModel.text)
            assertTrue(bench.model.requests.isEmpty())

            bench.network.change(NetworkState.CONNECTED)
            bench.model.willAnswer(
                flow {
                    emit(ModelEvent.TextAdded("The backups"))
                    awaitCancellation()
                },
            )
            viewModel.questions.ask("What is wrong?")
            assertTrue(viewModel.shown.isRunning)
            viewModel.questions.send()

            assertEquals(QUESTION, viewModel.text)
            assertEquals(1, bench.model.requests.size)

            viewModel.stop()

            assertFalse(viewModel.shown.isRunning)
            assertEquals("The backups" to TurnEnd.Stopped, viewModel.turn.answer to viewModel.turn.end)
        }

    @Test
    fun `the field gets a question back each time that the app refuses it`() =
        runTest {
            val viewModel = chat()
            bench.settings.choose(home, AssistantChoice(connection = null))

            repeat(2) {
                viewModel.send(QUESTION)

                assertEquals(QUESTION, viewModel.text)
                assertEquals(ChatProblem.OFF, viewModel.shown.problem)
            }
            assertNull(viewModel.shown.model)
        }

    @Test
    fun `a removed chip stays away until another screen or another chat follows`() =
        runTest {
            val viewModel = chat()
            viewModel.look(CONTEXT)
            viewModel.removeContext()
            viewModel.look(CONTEXT.copy(active = 6))
            assertEquals(ScreenContext.Nothing, viewModel.shown.context)

            viewModel.sendWithAnswer()
            assertFalse(bench.sent, "active alerts" in bench.sent)

            viewModel.look(ScreenContext.Silences(active = 2))
            assertEquals(ScreenContext.Silences(active = 2), viewModel.shown.context)
            viewModel.look(CONTEXT)
            viewModel.startNew()
            assertEquals(CONTEXT, viewModel.shown.context)
        }

    /** The line above the field says where the next question goes, so it must not name a later setting. */
    @Test
    fun `a chat keeps its model and only a lower access applies to it`() =
        runTest {
            val viewModel = chat()
            viewModel.sendWithAnswer()

            bench.settings.choose(home, AssistantChoice(CLOUD.id, Access.READ_ONLY))
            assertEquals(MODEL.copy(access = Access.READ_ONLY), viewModel.shown.model)

            bench.settings.choose(home, AssistantChoice(LOCAL.id, Access.FREE_QUERIES))
            assertEquals(MODEL, viewModel.shown.model)

            viewModel.startNew()
            val next = ChatModel(name = "qwen", server = "models.home.example.org", access = Access.FREE_QUERIES)
            assertEquals(next, viewModel.shown.model)
        }

    @Test
    fun `the deletion of the open chat starts a new one and a failure keeps it`() =
        runTest {
            val viewModel = chat()
            viewModel.sendWithAnswer()
            val id = checkNotNull(viewModel.shown.chat)

            bench.chats.error = StackError.StorageFailed
            viewModel.delete(id)
            assertEquals(StackError.StorageFailed, viewModel.shown.error)
            assertEquals(id, viewModel.shown.chat)

            bench.chats.error = null
            viewModel.delete(id)
            assertNull(viewModel.shown.error)
            assertNull(viewModel.shown.chat)
            assertTrue(viewModel.shown.kept.isEmpty())
        }

    /** The page of the settings can be next to the chat in a wide window. */
    @Test
    fun `the deletion of all chats in the settings closes the open one`() =
        runTest {
            val viewModel = chat()
            viewModel.sendWithAnswer()
            assertNotNull(viewModel.shown.chat)

            bench.chats.deleteAll(home)

            assertNull(viewModel.shown.chat)
            assertTrue(viewModel.shown.turns.isEmpty())
        }

    @Test
    fun `the deletion of all chats leaves one that the phone does not keep`() =
        runTest {
            bench.chats.save(sampleChat())
            val viewModel = chat(AssistantChoice(CLOUD.id, areChatsKept = false))
            viewModel.sendWithAnswer()
            assertEquals(1, viewModel.shown.kept.size)

            bench.chats.deleteAll(home)

            assertTrue(viewModel.shown.kept.isEmpty())
            assertEquals(QUESTION, viewModel.turn.question)
        }

    @Test
    fun `the chat opens again after the end of the process and its text is not in the saved state`() =
        runTest {
            val saved = SavedStateHandle()
            val before = chat(saved = saved)
            before.sendWithAnswer()
            before.questions.draft.setTextAndPlaceCursorAtEnd("And now?")
            val id = checkNotNull(before.shown.chat)

            assertEquals(listOf<Any?>(id.value), saved.keys().map { saved.get<Any>(it) })
            val after = chat(saved = SavedStateHandle(saved.keys().associateWith { saved.get<Any>(it) }))

            assertEquals(id, after.shown.chat)
            assertEquals(ANSWERED, after.turn.answer)
        }

    /** The cards of the chat before stay on the screen until the opened one is read, and both start with number 1. */
    @Test
    fun `a tap on a card changes only the chat of the card`() =
        runTest {
            val viewModel = chat()
            val chats = listOf("first", "second").map { id -> sampleChat(id).withSuggestion() }
            chats.forEach { bench.chats.save(it) }
            viewModel.open(chats[0].id)
            val before = viewModel.actions(LINKS, viewModel.shown.chat).suggestions
            viewModel.open(chats[1].id)

            before.onDismiss(suggestion().id)
            assertEquals(SuggestionStatus.Open(), viewModel.status)

            viewModel.actions(LINKS, viewModel.shown.chat).suggestions.onDismiss(suggestion().id)
            assertEquals(SuggestionStatus.Dismissed, viewModel.status)
        }

    @Test
    fun `nothing stays for the next owner`() =
        runTest {
            val viewModel = chat()
            viewModel.sendWithAnswer()
            viewModel.questions.draft.setTextAndPlaceCursorAtEnd("And now?")

            bench.profiles.activate(WORK.id)

            assertEquals(ChatScreenState(), viewModel.shown)
            assertEquals("", viewModel.text)
        }

    private fun Chat.withSuggestion() = copy(turns = listOf(TURN.copy(suggestions = listOf(suggestion()))))

    private fun ChatViewModel.send(question: String) {
        questions.draft.setTextAndPlaceCursorAtEnd(question)
        questions.send()
    }

    private fun ChatViewModel.sendWithAnswer() {
        bench.model.willAnswer(ModelEvent.TextAdded(ANSWERED), finished(ANSWERED))
        send(QUESTION)
    }

    private fun TestScope.chat(
        choice: AssistantChoice = AssistantChoice(CLOUD.id, Access.SUGGEST_CHANGES),
        saved: SavedStateHandle = SavedStateHandle(),
    ): ChatViewModel {
        bench.settings.choose(home, choice)
        val viewModel = bench.viewModel(saved)
        viewModel.state.launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
        return viewModel
    }
}
