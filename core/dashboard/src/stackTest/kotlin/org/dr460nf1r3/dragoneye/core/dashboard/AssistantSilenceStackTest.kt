package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatEngine
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatServices
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatState
import org.dr460nf1r3.dragoneye.core.assistant.engine.OpenChats
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall
import org.dr460nf1r3.dragoneye.core.assistant.suggest.Suggestion
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAssistantSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeChatStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeModelClient
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.fakes.own
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID
import kotlin.time.Duration.Companion.seconds

private val LIMIT = 30.seconds

/** A model suggests a silence, and the user confirms it with the rights of their role in Grafana. */
class AssistantSilenceStackTest {
    private val profile = TestStack.profile
    private val scope = CoroutineScope(SupervisorJob())
    private val name = "Test-${UUID.randomUUID()}"

    @After
    fun close() {
        scope.cancel()
    }

    @Test
    fun `an Editor confirms a silence and takes it back`() =
        runBlocking {
            val assistant = WiredAssistant(WiredApp(), StackHttp(StackUser.EDITOR))
            val engine = chatWith(assistant)
            val suggestion = engine.suggested()
            assertEquals("Nothing is written before the tap", emptyList<Silence>(), assistant.silencesOfTest())

            engine.suggestions.confirm(engine.openChat(), suggestion.id)

            engine.awaitStatus { it is SuggestionStatus.Done }
            val created = assistant.silencesOfTest().single()
            assertEquals(SilenceState.ACTIVE, created.state)
            assertTrue(created.comment, "Planned work" in created.comment)

            engine.suggestions.undo(engine.openChat(), suggestion.id)

            engine.awaitStatus { it == SuggestionStatus.Undone }
            assertEquals(SilenceState.EXPIRED, assistant.silencesOfTest().single().state)
        }

    @Test
    fun `the confirmation of a Viewer writes nothing and says why`() =
        runBlocking {
            val assistant = WiredAssistant(WiredApp(), StackHttp(StackUser.VIEWER))
            val engine = chatWith(assistant)

            val suggestion = engine.suggested()
            engine.suggestions.confirm(engine.openChat(), suggestion.id)

            val status = engine.awaitStatus { it != SuggestionStatus.Open() && it != SuggestionStatus.Running }
            assertTrue("$status", (status as? SuggestionStatus.Open)?.error is StackError.Forbidden)
            assertEquals(emptyList<Silence>(), assistant.silencesOfTest())
        }

    private suspend fun chatWith(assistant: WiredAssistant): ChatEngine {
        val settings = FakeAssistantSettings()
        settings.save(CONNECTION)
        settings.update(profile.id) { it.copy(connection = CONNECTION.id) }
        settings.update(profile.id) { it.copy(access = Access.SUGGEST_CHANGES) }
        val input =
            """{"kind": "CREATE", "matchers": ["alertname=\"$name\""], "minutes": 5, "comment": "Planned work"}"""
        val model = FakeModelClient()
        model.willAnswer(answer("", ToolCall(id = "1", name = ToolName.SUGGEST_SILENCE.text, input = input)))
        model.willAnswer(answer("Done."))
        val services =
            ChatServices(
                own = FakeProfileStore(profile).own(),
                models = model,
                settings = settings,
                chats = FakeChatStore(),
                open = OpenChats(),
            )
        return assistant.chat(services, scope)
    }

    private suspend fun ChatEngine.suggested(): Suggestion {
        ask("Silence the test alert")
        val state = await { !it.isRunning && it.chat != null }
        val turn = checkNotNull(state.chat).turns.last()
        return checkNotNull(turn.suggestions.singleOrNull()) { "The steps are ${turn.steps}" }
    }

    private fun ChatEngine.openChat(): ChatId = checkNotNull(state.value.chat).id

    private suspend fun ChatEngine.awaitStatus(isWanted: (SuggestionStatus) -> Boolean): SuggestionStatus {
        val state = await { state -> state.status()?.let(isWanted) == true }
        return checkNotNull(state.status())
    }

    private suspend fun ChatEngine.await(isWanted: (ChatState) -> Boolean): ChatState =
        withTimeout(LIMIT) { state.first(isWanted) }

    private fun ChatState.status(): SuggestionStatus? =
        chat
            ?.turns
            ?.last()
            ?.suggestions
            ?.lastOrNull()
            ?.status

    private suspend fun WiredAssistant.silencesOfTest(): List<Silence> =
        silences
            .silences(profile)
            .expectSuccess()
            .filter { LabelMatcher(name = "alertname", value = name) in it.matchers }

    private fun answer(
        text: String,
        vararg calls: ToolCall,
    ) = ModelEvent.Finished(
        answer = ModelMessage.Answer(text, calls.toList(), raw = JsonPrimitive(text)),
        isComplete = true,
        usage = null,
    )

    private companion object {
        val CONNECTION =
            ModelConnection(
                id = ConnectionId("model"),
                format = ApiFormat.ANTHROPIC,
                address = "https://model.example.org",
                model = "sample",
            )
    }
}
