package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import mockwebserver3.MockResponse
import okhttp3.HttpUrl.Companion.toHttpUrl
import okio.Buffer
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiKey
import org.dr460nf1r3.dragoneye.core.assistant.connection.KeyHeader
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolDescription
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private val SCHEMA = """{"type":"object","properties":{"query":{"type":"string"}}}""".toJsonObject()!!
private val TOOLS = listOf(ToolDescription(name = "query_metrics", description = "Runs PromQL.", schema = SCHEMA))
private val RESULTS =
    ModelMessage.Results(
        listOf(
            ToolResult(callId = "call_1", content = "1"),
            ToolResult(callId = "call_2", content = "No", isError = true),
        ),
    )

private fun answerOf(vararg raw: String) =
    ModelMessage.Answer(
        text = "",
        calls = listOf(ToolCall(id = "call_1", name = "query_metrics", input = "{}")),
        raw = JsonArray(raw.map { it.toJsonObject()!! }),
    )

private val TRANSPORT = setOf(":authority", ":method", ":path", ":scheme", "content-length")

/** What the server of each format gets. */
internal class RequestTest {
    @get:Rule
    val models = ModelServerRule()

    private fun bodyOf(
        format: ApiFormat,
        messages: List<ModelMessage>,
    ): JsonObject {
        models.eventsOf(models.request(format, messages).copy(tools = TOOLS), MockResponse(body = ""))
        return models.takeBody()
    }

    private fun assertBody(
        expected: String,
        actual: JsonObject,
    ) = assertEquals(expected.toJsonObject(), actual)

    @Test
    fun `Anthropic gets the blocks of its answer and the results in one message`() {
        val block = """{"type":"thinking","thinking":"","signature":"c2ln"}"""
        assertBody(
            """{"model":"small","max_tokens":16000,"stream":true,"system":"Be short.",""" +
                """"tools":[{"name":"query_metrics","description":"Runs PromQL.","input_schema":$SCHEMA}],""" +
                """"messages":[{"role":"user","content":"${QUESTION.text}"},""" +
                """{"role":"assistant","content":[$block]},""" +
                """{"role":"user","content":[{"type":"tool_result","tool_use_id":"call_1","content":"1"},""" +
                """{"type":"tool_result","tool_use_id":"call_2","content":"No","is_error":true}]}]}""",
            bodyOf(ApiFormat.ANTHROPIC, listOf(QUESTION, answerOf(block), RESULTS)),
        )
    }

    /** Nothing of the conversation may stay at the server. */
    @Test
    fun `the responses request stores nothing and has the encrypted reasoning`() {
        val item = """{"type":"reasoning","encrypted_content":"Z2VoZWlt"}"""
        assertBody(
            """{"model":"small","stream":true,"store":false,"include":["reasoning.encrypted_content"],""" +
                """"instructions":"Be short.","tools":[{"type":"function","name":"query_metrics",""" +
                """"description":"Runs PromQL.","parameters":$SCHEMA,"strict":false}],""" +
                """"input":[{"role":"user","content":"${QUESTION.text}"},$item,""" +
                """{"type":"function_call_output","call_id":"call_1","output":"1"},""" +
                """{"type":"function_call_output","call_id":"call_2","output":"Error: No"}]}""",
            bodyOf(ApiFormat.OPENAI_RESPONSES, listOf(QUESTION, answerOf(item), RESULTS)),
        )
    }

    @Test
    fun `the chat request has a message for each result`() {
        val raw = """{"role":"assistant","content":"It","reasoning_content":"R"}"""
        val answer = ModelMessage.Answer("It", emptyList(), raw.toJsonObject()!!)
        assertBody(
            """{"model":"small","stream":true,"tools":[{"type":"function","function":{"name":"query_metrics",""" +
                """"description":"Runs PromQL.","parameters":$SCHEMA}}],""" +
                """"messages":[{"role":"system","content":"Be short."},""" +
                """{"role":"user","content":"${QUESTION.text}"},""" +
                """$raw,{"role":"tool","tool_call_id":"call_1","content":"1"},""" +
                """{"role":"tool","tool_call_id":"call_2","content":"Error: No"}]}""",
            bodyOf(ApiFormat.OPENAI_CHAT, listOf(QUESTION, answer, RESULTS)),
        )
    }

    /** Some models refuse a changed history or lose their reasoning. */
    @Test
    fun `each request begins with the text of the one before`() {
        val streams =
            mapOf(
                ApiFormat.ANTHROPIC to
                    streamOf(
                        started(0, """{"type":"thinking","thinking":"","signature":"c2/ln\u00e9"}"""),
                        started(1, """{"type":"tool_use","id":"call_1","name":"a","input":{}}"""),
                        added(1, """{"type":"input_json_delta","partial_json":"{\"b\": 1.0, \"a\": 2}"}"""),
                        reason("tool_use"),
                        STOP,
                    ),
                ApiFormat.OPENAI_RESPONSES to
                    streamOf(
                        """{"type":"response.completed","response":{"output":[""" +
                            """{"type":"function_call","call_id":"call_1",""" +
                            """"name":"a","arguments":"{ \"b\": 1.0 }"}]}}""",
                    ),
                ApiFormat.OPENAI_CHAT to
                    streamOf(
                        """{"choices":[{"delta":{"tool_calls":[{"index":0,"id":"call_1","function":{"name":"a",""" +
                            """"arguments":"{ }"}}]},"finish_reason":"tool_calls"}]}""",
                    ),
            )

        streams.forEach { (format, stream) ->
            val first = listOf(QUESTION)
            val answer = models.eventsOf(models.request(format, first), stream).finished().answer
            val before = models.server.takeRequest().text()
            val second = first + answer + RESULTS
            models.eventsOf(models.request(format, second), MockResponse(body = ""))
            val after = models.server.takeRequest().text()
            models.eventsOf(models.request(format, second + ModelMessage.User("And now?")), MockResponse(body = ""))
            val last = models.server.takeRequest().text()

            assertTrue("$format", after.startsWith(before.removeSuffix("]}")))
            assertTrue("$format", last.startsWith(after.removeSuffix("]}")))
        }
    }

    @Test
    fun `only the official host gets the fields that another server can refuse`() {
        val optional = mapOf("cache_control" to ApiFormat.ANTHROPIC, "stream_options" to ApiFormat.OPENAI_CHAT)

        optional.forEach { (field, format) ->
            val official = "https://${format.wire().officialHost}"
            listOf(official to true, "https://models.example.org" to false, "$official.example.org" to false)
                .forEach { (address, isSent) ->
                    val body = requestTo(models.connection(format, address)).second
                    assertEquals("$address $field", isSent, field in body)
                }
        }
        val other = requestTo(models.connection(ApiFormat.ANTHROPIC, "https://api.openai.com")).second
        assertEquals(false, "cache_control" in other)
    }

    @Test
    fun `the address can have a path, the version and a slash at its end`() {
        val expected =
            mapOf(
                "https://api.anthropic.com" to "/v1/messages",
                "https://api.anthropic.com/" to "/v1/messages",
                " https://api.anthropic.com/v1 ".trim() to "/v1/messages",
                "https://models.example.org/v1/" to "/v1/messages",
                "https://models.example.org/llm" to "/llm/v1/messages",
                "https://models.example.org:8443/llm/v1/" to "/llm/v1/messages",
                "https://models.example.org/a%2Fb" to "/a%2Fb/v1/messages",
            )

        val found =
            expected.mapValues { (address, _) ->
                requestTo(models.connection(ApiFormat.ANTHROPIC, address)).first.toHttpUrl().encodedPath
            }

        assertEquals(expected, found)
    }

    private fun requestTo(connection: ModelConnection): Pair<String, JsonObject> {
        val request = Endpoint(connection).answer(models.request(connection.format).copy(connection = connection))
        val body = Buffer().also { checkNotNull(request.body).writeTo(it) }.readUtf8()
        return "${request.url}" to body.toJsonObject()!!
    }

    /** The server gets nothing about the user or the stack, so a new header must be a decision. */
    @Test
    fun `the request has only the fixed headers and the key in the right one`() {
        val anthropic = models.connection(ApiFormat.ANTHROPIC)
        val chat = models.connection(ApiFormat.OPENAI_CHAT)
        val keyHeaders =
            listOf(
                anthropic to mapOf("anthropic-version" to "2023-06-01", "x-api-key" to KEY),
                anthropic.copy(keyHeader = KeyHeader.BEARER) to
                    mapOf("anthropic-version" to "2023-06-01", "authorization" to "Bearer $KEY"),
                chat to mapOf("authorization" to "Bearer $KEY"),
                chat.copy(key = null) to emptyMap(),
                chat.copy(key = ApiKey("")) to emptyMap(),
            )

        keyHeaders.forEach { (connection, expected) ->
            val cookie = MockResponse.Builder().addHeader(name = "Set-Cookie", value = "id=1").build()
            models.server.enqueue(cookie)
            val request = models.request(connection.format).copy(connection = connection)
            runBlocking { models.client.answer(request).toList() }
            val headers =
                models.server
                    .takeRequest()
                    .headers
                    .toMap() - TRANSPORT
            val fixed =
                mapOf(
                    "accept" to "text/event-stream",
                    "accept-encoding" to "gzip",
                    "content-type" to "application/json",
                    "user-agent" to "DragonEye",
                )
            assertEquals(fixed + expected, headers)
        }
    }

    @Test
    fun `an answer without content is not in the next request to Anthropic`() {
        val empty = ModelMessage.Answer("", emptyList(), JsonArray(emptyList()))

        val messages = bodyOf(ApiFormat.ANTHROPIC, listOf(QUESTION, empty, QUESTION)).getValue("messages").jsonArray

        assertEquals(List(2) { JsonPrimitive("user") }, messages.map { (it as JsonObject)["role"] })
    }
}
