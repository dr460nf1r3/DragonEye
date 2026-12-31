package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.CONNECTION
import org.dr460nf1r3.dragoneye.core.assistant.PROFILE
import org.dr460nf1r3.dragoneye.core.assistant.alert
import org.dr460nf1r3.dragoneye.core.assistant.call
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiKey
import org.dr460nf1r3.dragoneye.core.assistant.finished
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatSettingsTest {
    @Test
    fun `a profile without a connection sends nothing and gives the question back`() =
        runTest {
            val bench = AssistantBench(this)
            bench.settings.update(PROFILE.id) { it.copy(connection = null) }

            bench.ask("What is wrong?")

            val state = bench.engine.state.value
            assertEquals(ChatState(problem = ChatProblem.OFF, unsent = "What is wrong?"), state)
            assertEquals(0, bench.model.requests.size)
        }

    @Test
    fun `an empty question starts nothing`() =
        runTest {
            val bench = AssistantBench(this)

            bench.ask("  \n")

            assertEquals(ChatState(), bench.engine.state.value)
        }

    /** A chat with the thoughts of one model cannot continue with another one. */
    @Test
    fun `a chat keeps its model and its prompt, and gets a new key`() =
        runTest {
            val bench = answered()
            bench.settings.save(CONNECTION.copy(model = "second", key = ApiKey("sk-new")))
            bench.settings.update(PROFILE.id) { it.copy(prompt = "Another prompt") }

            bench.ask("And now?")

            val request = bench.model.requests.last()
            assertEquals("first" to ApiKey("sk-new"), request.connection.model to request.connection.key)
            assertEquals(
                bench.model.requests
                    .first()
                    .prompt,
                request.prompt,
            )

            bench.run { startNew() }
            bench.ask("A new chat")
            val next = bench.model.requests.last()
            assertEquals("second", next.connection.model)
            assertTrue(next.prompt, next.prompt.startsWith("Another prompt"))
        }

    /** The key of the new server must not go to the old one, and the old messages not to the new server. */
    @Test
    fun `a chat cannot go on with another server, another format or without its connection`() =
        runTest {
            val changes: List<suspend (AssistantBench) -> Unit> =
                listOf(
                    { it.settings.save(CONNECTION.copy(address = "https://other.example.org")) },
                    { it.settings.save(CONNECTION.copy(format = ApiFormat.OPENAI_CHAT)) },
                    { it.settings.delete(CONNECTION.id) },
                )
            changes.forEach { change ->
                val bench = answered()
                change(bench)

                bench.ask("And now?")

                val state = bench.engine.state.value
                assertEquals(ChatProblem.CONNECTION_CHANGED to "And now?", state.problem to state.unsent)
                assertEquals(1, bench.model.requests.size)
                assertEquals(1, bench.chat.turns.size)
            }
        }

    @Test
    fun `the setting can stop to keep the chats`() =
        runTest {
            val bench = AssistantBench(this)
            bench.settings.update(PROFILE.id) { it.copy(areChatsKept = false) }
            bench.model.answers(finished("Fine."))

            bench.ask()

            assertEquals("Fine.", bench.turn.answer)
            assertEquals(emptyList<Chat>(), bench.chats.chats(PROFILE.id).first())
        }

    /** The file of the chats and the backup of the settings are different things. */
    @Test
    fun `a chat has each part again after it was a file, and never the key`() =
        runTest {
            val bench = AssistantBench(this)
            val alert = alert("DiskFull")
            bench.alerts.alerts += alert
            bench.model.calls(
                call(ToolName.LIST_ALERTS),
                call(ToolName.QUERY_METRICS, """{"expression": "up"}"""),
                call(ToolName.SUGGEST_SAVED_QUERY, """{"name": "Up", "expression": "up", "language": "PROMQL"}"""),
            )
            bench.ask(context = ScreenContext.OneAlert(alert))
            bench.confirm()

            val text = Json.encodeToString(bench.chat)

            assertEquals(bench.chat, Json.decodeFromString<Chat>(text))
            assertFalse("sk-secret" in text)
            assertFalse(
                "sk-secret" in
                    bench.engine.state.value
                        .toString(),
            )
        }

    @Test
    fun `the model gets only the tools of the profile and of its access`() =
        runTest {
            val bench = AssistantBench(this, PROFILE.copy(lokiUid = null, relayUrl = null))
            bench.model.answers(finished("Fine."))

            bench.ask()

            val tools =
                bench.model.requests
                    .single()
                    .tools
                    .map { it.name }
            assertEquals(
                bench.chat.setup.tools
                    .map { it.text },
                tools,
            )
            assertFalse(tools.any { it == "query_logs" || it == "alert_history" })
            assertNull(bench.engine.state.value.problem)
        }

    private fun TestScope.answered() =
        AssistantBench(this).also { bench ->
            bench.model.answers(finished("Fine."))
            bench.ask()
        }
}
