package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.TokenUsage
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private val FORMAT = ApiFormat.OPENAI_CHAT
private const val END = "[DONE]"

private fun delta(
    fields: String,
    reason: String? = null,
): String {
    val end = if (reason == null) "null" else "\"$reason\""
    return """{"object":"chat.completion.chunk","choices":[{"index":0,"delta":{$fields},"finish_reason":$end}]}"""
}

private fun calls(vararg calls: String) = delta(""""tool_calls":[${calls.joinToString(",")}]""")

internal class ChatStreamTest {
    @get:Rule
    val models = ModelServerRule()

    private fun endOf(vararg events: String) = models.eventsOf(models.request(FORMAT), streamOf(*events)).finished()

    private fun failureOf(vararg events: String) = models.failureOf(FORMAT, streamOf(*events))

    @Test
    fun `reads the text, the tokens and a field that the app does not know`() {
        val end =
            endOf(
                delta(""""role":"assistant","content":"""""),
                delta(""""role":"assistant","reasoning_content":"The """"),
                delta(""""reasoning_content":"disk","content":null"""),
                delta(""""content":"It is """"),
                delta(""""content":"full.""""),
                delta("", reason = "stop"),
                """{"choices":[],"usage":{"prompt_tokens":9,"completion_tokens":12}}""",
                END,
            )

        assertEquals("It is full.", end.answer.text)
        val raw = """{"role":"assistant","content":"It is full.","reasoning_content":"The disk"}"""
        assertEquals(raw.toJsonObject(), end.answer.raw)
        assertEquals(true to TokenUsage(input = 9, output = 12), end.isComplete to end.usage)
    }

    @Test
    fun `puts the pieces of two calls together and keeps what the server added to them`() {
        val end =
            endOf(
                calls(
                    """{"index":0,"id":"call_1","type":"function",""" +
                        """"function":{"name":"query_metrics","arguments":""},""" +
                        """"extra_content":{"signature":"c2ln"}}""",
                ),
                calls("""{"index":0,"function":{"arguments":"{\"query\":"}}"""),
                calls(
                    """{"index":1,"id":"call_2","type":"function",""" +
                        """"function":{"name":"list_alerts","arguments":"{"}}""",
                ),
                calls(
                    """{"index":0,"id":"call_1","type":"function",""" +
                        """"function":{"name":"query_metrics","arguments":"\"up\"}"}}""",
                ),
                calls("""{"index":1,"function":{"arguments":"}"}}"""),
                delta("", reason = "tool_calls"),
                END,
            )

        val expected =
            listOf(
                ToolCall(id = "call_1", name = "query_metrics", input = """{"query":"up"}"""),
                ToolCall(id = "call_2", name = "list_alerts", input = "{}"),
            )
        assertEquals(expected, end.answer.calls)
        val raw = end.answer.raw as JsonObject
        assertEquals(JsonNull, raw["content"])
        val first =
            """{"id":"call_1","type":"function",""" +
                """"function":{"name":"query_metrics","arguments":"{\"query\":\"up\"}"},""" +
                """"extra_content":{"signature":"c2ln"}}"""
        assertEquals(first.toJsonObject(), raw.children("tool_calls").first())
    }

    @Test
    fun `accepts whole calls without an index and an end without its mark`() {
        val end =
            endOf(
                calls("""{"id":"a","function":{"name":"list_alerts","arguments":"{}"}}"""),
                calls("""{"id":"b","function":{"name":"list_rules","arguments":"{}"}}"""),
                delta("", reason = "stop"),
            )

        assertEquals(listOf("a" to "list_alerts", "b" to "list_rules"), end.answer.calls.map { it.id to it.name })
        assertEquals(true, end.isComplete)
    }

    @Test
    fun `the limit of the length gives an incomplete answer`() {
        assertEquals(false, endOf(delta(""""content":"It"""", reason = "length"), END).isComplete)
    }

    @Test
    fun `a refusal and the filter of the provider are no answer`() {
        assertEquals(
            ModelFailure.Refused("Not this."),
            failureOf(
                delta(""""refusal":"Not """"),
                delta(""""refusal":"this.""""),
                delta("", reason = "stop"),
                END,
            ),
        )
        assertEquals(ModelFailure.Refused(null), failureOf(delta("", reason = "content_filter"), END))
    }

    @Test
    fun `an error inside the stream has its reason`() {
        val expected =
            mapOf(
                """{"message":"Later","code":429}""" to ModelFailure.LimitReached(null),
                """{"message":"Later","type":"server_error","code":null}""" to ModelFailure.Server(500, "Later"),
                """{"message":"No key","code":"invalid_api_key"}""" to ModelFailure.KeyRefused,
                "\"Later\"" to ModelFailure.Server(500, "Later"),
            )

        assertEquals(expected, expected.mapValues { (error, _) -> failureOf("""{"error":$error}""") })
    }

    /** A call could otherwise run without the end of its input. */
    @Test
    fun `an end without a reason is a broken connection`() {
        assertEquals(
            ModelFailure.Interrupted,
            failureOf(calls("""{"index":0,"id":"a","function":{"name":"list_alerts","arguments":"{"}}"""), END),
        )
    }
}
