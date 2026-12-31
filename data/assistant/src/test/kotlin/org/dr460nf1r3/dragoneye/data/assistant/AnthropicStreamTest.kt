package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.serialization.json.jsonArray
import mockwebserver3.MockResponse
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.TokenUsage
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private val FORMAT = ApiFormat.ANTHROPIC
private const val START =
    """{"type":"message_start","message":{"id":"msg_1","role":"assistant","content":[],""" +
        """"usage":{"input_tokens":10,"cache_creation_input_tokens":5,""" +
        """"cache_read_input_tokens":100,"output_tokens":1}}}"""

internal class AnthropicStreamTest {
    @get:Rule
    val models = ModelServerRule()

    private fun eventsOf(vararg events: String) = models.eventsOf(models.request(FORMAT), streamOf(*events))

    @Test
    fun `reads the thinking, the text and two calls, and keeps each block`() {
        val events =
            eventsOf(
                START,
                started(0, """{"type":"thinking","thinking":"","signature":""}"""),
                added(0, """{"type":"thinking_delta","thinking":"The disk "}"""),
                added(0, """{"type":"thinking_delta","thinking":"first."}"""),
                """{"type":"ping"}""",
                added(0, """{"type":"signature_delta","signature":"c2ln"}"""),
                """{"type":"content_block_stop","index":0}""",
                started(1, """{"type":"text","text":""}"""),
                added(1, """{"type":"text_delta","text":"I look"}"""),
                added(1, """{"type":"text_delta","text":" at it."}"""),
                started(2, """{"type":"tool_use","id":"toolu_1","name":"query_metrics","input":{}}"""),
                added(2, """{"type":"input_json_delta","partial_json":""}"""),
                added(2, """{"type":"input_json_delta","partial_json":"{\"query\":"}"""),
                added(2, """{"type":"input_json_delta","partial_json":" \"up\"}"}"""),
                started(
                    3,
                    """{"type":"tool_use","id":"toolu_2","name":"list_alerts","input":{},"caller":{"type":"direct"}}""",
                ),
                reason("tool_use"),
                STOP,
            )

        val end = events.finished()
        assertEquals(listOf("I look", " at it."), events.dropLast(1).map { (it as ModelEvent.TextAdded).text })
        assertEquals("I look at it.", end.answer.text)
        assertEquals(
            listOf(
                ToolCall(id = "toolu_1", name = "query_metrics", input = """{"query": "up"}"""),
                ToolCall(id = "toolu_2", name = "list_alerts", input = "{}"),
            ),
            end.answer.calls,
        )
        val raw =
            """{"content":[{"type":"thinking","thinking":"The disk first.","signature":"c2ln"},""" +
                """{"type":"text","text":"I look at it."},""" +
                """{"type":"tool_use","id":"toolu_1","name":"query_metrics","input":{"query":"up"}},""" +
                """{"type":"tool_use","id":"toolu_2","name":"list_alerts","input":{},"caller":{"type":"direct"}}]}"""
        assertEquals(checkNotNull(raw.toJsonObject())["content"], end.answer.raw)
        assertEquals(true to TokenUsage(input = 115, output = 42), end.isComplete to end.usage)
    }

    @Test
    fun `two texts are two paragraphs, and an empty one is not kept`() {
        val end =
            eventsOf(
                START,
                started(0, """{"type":"text","text":"First."}"""),
                started(1, """{"type":"text","text":""}"""),
                started(2, """{"type":"text","text":""}"""),
                added(2, """{"type":"text_delta","text":"Second."}"""),
                reason("end_turn"),
                STOP,
            ).finished()

        assertEquals("First.\n\nSecond.", end.answer.text)
        assertEquals(2, end.answer.raw.jsonArray.size)
    }

    /** The user must see the text up to the limit, but a call can lack its end. */
    @Test
    fun `an answer that the limit stops is not complete, and the next request can still have it`() {
        val end =
            eventsOf(
                START,
                started(0, """{"type":"tool_use","id":"toolu_1","name":"query_logs","input":{}}"""),
                added(0, """{"type":"input_json_delta","partial_json":"{\"query\": \"{app"}"""),
                reason("max_tokens"),
                STOP,
            ).finished()

        assertEquals(false, end.isComplete)
        assertEquals(
            """{"query": "{app""",
            end.answer.calls
                .single()
                .input,
        )
        assertEquals(
            """{"INVALID_JSON":"{\"query\": \"{app"}""",
            "${(
                end.answer.raw.jsonArray
                    .single() as Map<*, *>
            )["input"]}",
        )
    }

    @Test
    fun `gives the reason of a refusal and of a conversation that is too long`() {
        val details = ""","stop_details":{"type":"refusal","category":"cyber","explanation":"Not this one."}"""
        val category = ""","stop_details":{"type":"refusal","category":"cyber","explanation":null}"""
        val expected =
            mapOf(
                reason("refusal", more = details) to ModelFailure.Refused("Not this one."),
                reason("refusal", more = category) to ModelFailure.Refused("cyber"),
                reason("refusal") to ModelFailure.Refused(null),
                reason("model_context_window_exceeded") to ModelFailure.ConversationTooLong,
            )

        assertEquals(expected, expected.mapValues { (end, _) -> failureOf(START, end, STOP) })
    }

    @Test
    fun `an error inside the stream has the same meaning as its status`() {
        val expected =
            mapOf(
                "overloaded_error" to ModelFailure.Server(status = 529, message = "Later"),
                "api_error" to ModelFailure.Server(status = 500, message = "Later"),
                "rate_limit_error" to ModelFailure.LimitReached(null),
                "authentication_error" to ModelFailure.KeyRefused,
            )

        val found =
            expected.mapValues { (name, _) ->
                failureOf(START, """{"type":"error","error":{"type":"$name","message":"Later"}}""")
            }
        assertEquals(expected, found)
    }

    @Test
    fun `a stream without its last event is a broken connection, and the text before it arrives`() {
        val events =
            eventsOf(
                START,
                started(0, """{"type":"text","text":""}"""),
                added(0, """{"type":"text_delta","text":"The disk"}"""),
            )

        assertEquals(listOf(ModelEvent.TextAdded("The disk"), ModelEvent.Failed(ModelFailure.Interrupted)), events)
    }

    @Test
    fun `an answer that is no stream of this format is unreadable`() {
        val call = started(0, """{"type":"tool_use","name":"query_logs","input":{}}""")
        val answers =
            listOf(
                MockResponse(body = "<html>"),
                MockResponse(body = ""),
                streamOf("{"),
                streamOf("[]"),
                streamOf(START, call, reason("tool_use"), STOP),
            )

        answers.forEach { assertEquals(ModelFailure.Unreadable, models.failureOf(FORMAT, it)) }
    }

    private fun failureOf(vararg events: String) = models.failureOf(FORMAT, streamOf(*events))
}
