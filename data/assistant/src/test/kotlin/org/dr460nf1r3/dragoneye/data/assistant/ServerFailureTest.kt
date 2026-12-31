package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.SocketEffect
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiKey
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

private const val SERVER_TEXT = """{"type":"error","error":{"type":"any","message":"Text"}}"""

internal class ServerFailureTest {
    @get:Rule
    val models = ModelServerRule()

    private fun answer(
        status: Int,
        body: String = SERVER_TEXT,
        vararg headers: Pair<String, String>,
    ): MockResponse {
        val answer = MockResponse.Builder().code(status).body(body)
        headers.forEach { (name, value) -> answer.addHeader(name, value) }
        return answer.build()
    }

    @Test
    fun `each status has its reason in each format`() {
        val expected =
            mapOf(
                400 to ModelFailure.Server(400, "Text"),
                401 to ModelFailure.KeyRefused,
                403 to ModelFailure.KeyRefused,
                404 to ModelFailure.NotFound("Text"),
                413 to ModelFailure.ConversationTooLong,
                429 to ModelFailure.LimitReached(null),
                500 to ModelFailure.Server(500, "Text"),
                529 to ModelFailure.Server(529, "Text"),
            )

        ApiFormat.entries.forEach { format ->
            assertEquals(expected, expected.mapValues { (status, _) -> models.failureOf(format, answer(status)) })
        }
    }

    @Test
    fun `a limit tells its waiting time if the server gives one in seconds`() {
        val expected = mapOf("30" to 30L, "Wed, 21 Oct 2026 07:28:00 GMT" to null, "-1" to null)

        val found =
            expected.mapValues { (value, _) ->
                models.failureOf(ApiFormat.ANTHROPIC, answer(429, SERVER_TEXT, "Retry-After" to value))
            }

        assertEquals(expected.mapValues { (_, seconds) -> ModelFailure.LimitReached(seconds) }, found)
    }

    @Test
    fun `finds a conversation that is too long in the answers of different servers`() {
        val bodies =
            listOf(
                """{"type":"error","error":{"type":"invalid_request_error","message":"prompt is too long: 9"}}""",
                """{"error":{"message":"Too many","type":"invalid_request_error","code":"context_length_exceeded"}}""",
                """{"error":{"code":400,"message":"Too many","type":"exceed_context_size_error"}}""",
                """{"object":"error","message":"This model's maximum context length is 8192 tokens","code":400}""",
            )

        bodies.forEach { body ->
            assertEquals(
                body,
                ModelFailure.ConversationTooLong,
                models.failureOf(ApiFormat.OPENAI_CHAT, answer(400, body)),
            )
        }
    }

    /** Another server would get the key and the question. */
    @Test
    fun `does not follow a redirect`() {
        listOf(301, 302, 307, 308).forEach { status ->
            val answer = answer(status, "", "Location" to "${models.address}/other")

            assertEquals(ModelFailure.Redirected, models.failureOf(ApiFormat.ANTHROPIC, answer))
        }
        assertEquals(4, models.server.requestCount)
    }

    @Test
    fun `the text of the server is one short line without the key`() {
        val text = "Refused\\u0007 $KEY\\n" + "x".repeat(1_000)
        val failure = models.failureOf(ApiFormat.OPENAI_CHAT, answer(500, """{"error":"$text"}"""))

        val message = (failure as ModelFailure.Server).message.orEmpty()
        assertEquals(300, message.length)
        assertEquals("Refused  … xxx", message.take(14))
    }

    @Test
    fun `an error page without the text of the format has no message`() {
        listOf("<html>", "[]", "", """{"error":7}""", "x".repeat(100_000)).forEach { body ->
            assertEquals(ModelFailure.Server(502, null), models.failureOf(ApiFormat.ANTHROPIC, answer(502, body)))
        }
    }

    @Test
    fun `a connection that breaks after the request is interrupted`() {
        val events = """data: {"type":"ping"}""" + "\n\n" + "x".repeat(1_000)
        val broken =
            MockResponse
                .Builder()
                .body(events)
                .onResponseBody(SocketEffect.ShutdownConnection)
                .build()
        val silent = MockResponse.Builder().onResponseStart(SocketEffect.Stall).build()

        assertEquals(ModelFailure.Interrupted, models.failureOf(ApiFormat.ANTHROPIC, broken))

        models.server.enqueue(silent)
        val impatient = models.clientWith(silence = 200.milliseconds)
        val events2 = runBlocking { impatient.answer(models.request(ApiFormat.ANTHROPIC)).toList() }
        assertEquals(listOf(ModelEvent.Failed(ModelFailure.Interrupted)), events2)
    }

    @Test
    fun `a server that is not there is unreachable`() {
        models.server.close()

        val events = runBlocking { models.client.answer(models.request(ApiFormat.ANTHROPIC)).toList() }

        assertEquals(listOf(ModelEvent.Failed(ModelFailure.Unreachable)), events)
    }

    @Test
    fun `a certificate of the user counts only for a connection that permits it`() {
        val request = models.request(ApiFormat.ANTHROPIC)
        val strict = request.copy(connection = request.connection.copy(areUserCertificatesTrusted = false))

        val events = runBlocking { models.client.answer(strict).toList() }

        assertEquals(listOf(ModelEvent.Failed(ModelFailure.UntrustedCertificate)), events)
        assertEquals(0, models.server.requestCount)
    }

    @Test
    fun `stops to read an answer without an end`() {
        val line = "data: ${"x".repeat(17 * 1_048_576)}"

        assertEquals(
            ModelFailure.Unreadable,
            models.failureOf(ApiFormat.ANTHROPIC, MockResponse(body = line)),
        )
    }

    /** Such a text would use the whole stack of the process and end the app. */
    @Test
    fun `refuses an event that is nested too deep`() {
        val deep = """{"error":""".repeat(50_000)

        ApiFormat.entries.forEach { assertEquals(ModelFailure.Unreadable, models.failureOf(it, streamOf(deep))) }
    }

    @Test
    fun `an address or a key that no request can have gives an answer without a request`() {
        val request = models.request(ApiFormat.ANTHROPIC)
        val plain = request.connection.copy(address = models.address.replace(oldValue = "https", newValue = "http"))
        val withUser =
            request.connection.copy(address = models.address.replace(oldValue = "//", newValue = "//dragon@"))
        val wrongKey = request.connection.copy(key = ApiKey("a\nb"))
        val expected =
            mapOf(
                plain to ModelFailure.NotFound(null),
                withUser to ModelFailure.NotFound(null),
                wrongKey to ModelFailure.KeyRefused,
            )

        expected.forEach { (connection, failure) ->
            val events = runBlocking { models.client.answer(request.copy(connection = connection)).toList() }
            assertEquals(listOf(ModelEvent.Failed(failure)), events)
        }
        assertEquals(0, models.server.requestCount)
    }
}
