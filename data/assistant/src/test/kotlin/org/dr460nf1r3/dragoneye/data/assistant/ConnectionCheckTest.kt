package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.model.ConnectionCheck
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private const val UNKNOWN_MODEL = """{"error":{"message":"No model small","code":"model_not_found"}}"""

private fun chatWith(call: String?) =
    streamOf(
        """{"choices":[{"delta":{"content":"ok","tool_calls":[${call.orEmpty()}]},"finish_reason":"stop"}]}""",
    )

private val CALL = chatWith("""{"index":0,"id":"a","function":{"name":"connection_check","arguments":"{}"}}""")

internal class ConnectionCheckTest {
    @get:Rule
    val models = ModelServerRule()

    private fun check(
        format: ApiFormat,
        vararg answers: MockResponse,
    ): ConnectionCheck {
        answers.forEach(models.server::enqueue)
        return runBlocking { models.client.check(models.connection(format)) }
    }

    private fun paths() = List(models.server.requestCount) { models.server.takeRequest().target }

    @Test
    fun `a model that calls the tool works`() {
        val messages =
            streamOf(
                started(0, """{"type":"tool_use","id":"a","name":"connection_check","input":{}}"""),
                reason("tool_use"),
                STOP,
            )

        val connection = models.connection(ApiFormat.ANTHROPIC)
        assertEquals(ConnectionCheck.Works(connection), check(ApiFormat.ANTHROPIC, messages))
        assertEquals(listOf("connection_check"), models.takeBody().children("tools").map { it.text("name") })
    }

    @Test
    fun `a model without tools cannot be used`() {
        val refusal = MockResponse(code = 400, body = """{"error":{"message":"small does not support tools"}}""")

        listOf(chatWith(null), refusal).forEach { answer ->
            assertEquals(ConnectionCheck.Failed(ModelFailure.NoTools), check(ApiFormat.OPENAI_CHAT, answer))
        }
    }

    @Test
    fun `a server without the newer request gets the older one, and the result has this format`() {
        listOf(404, 405).forEach { status ->
            assertEquals(
                ConnectionCheck.Works(models.connection(ApiFormat.OPENAI_CHAT)),
                check(ApiFormat.OPENAI_RESPONSES, MockResponse(code = status), CALL),
            )
            assertEquals(
                listOf("/v1/responses", "/v1/chat/completions"),
                List(2) { models.server.takeRequest().target },
            )
        }
    }

    @Test
    fun `an unknown model is an error with the text of the server`() {
        assertEquals(
            ConnectionCheck.Failed(ModelFailure.NotFound("No model small")),
            check(ApiFormat.OPENAI_RESPONSES, MockResponse(404, body = UNKNOWN_MODEL), MockResponse(404)),
        )
        assertEquals(
            ConnectionCheck.Failed(ModelFailure.NotFound("No model small")),
            check(ApiFormat.OPENAI_RESPONSES, MockResponse(404), MockResponse(404, body = UNKNOWN_MODEL)),
        )
    }

    @Test
    fun `another failure and another format do not try the older request`() {
        assertEquals(
            ConnectionCheck.Failed(ModelFailure.KeyRefused),
            check(ApiFormat.OPENAI_RESPONSES, MockResponse(code = 401)),
        )
        assertEquals(
            ConnectionCheck.Failed(ModelFailure.NotFound(null)),
            check(ApiFormat.ANTHROPIC, MockResponse(code = 404)),
        )
        assertEquals(listOf("/v1/responses", "/v1/messages"), paths())
    }
}
