package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.serialization.json.JsonArray
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.TokenUsage
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private val FORMAT = ApiFormat.OPENAI_RESPONSES
private const val REASONING = """{"id":"rs_1","type":"reasoning","summary":[],"encrypted_content":"Z2VoZWlt"}"""
private const val MESSAGE =
    """{"id":"msg_1","type":"message","role":"assistant","phase":"commentary","status":"completed",""" +
        """"content":[{"type":"output_text","text":"I look.","annotations":[]}]}"""
private const val CALL =
    """{"id":"fc_1","type":"function_call","call_id":"call_1",""" +
        """"name":"query_metrics","arguments":"{\"query\":\"up\"}"}"""
private const val USAGE = """"usage":{"input_tokens":36,"output_tokens":87,"total_tokens":123}"""

private fun delta(
    text: String,
    index: Int = 1,
) = """{"type":"response.output_text.delta","output_index":$index,"content_index":0,"delta":"$text"}"""

private fun done(
    index: Int,
    item: String,
) = """{"type":"response.output_item.done","output_index":$index,"item":$item}"""

private fun completed(output: String) =
    """{"type":"response.completed","response":{"status":"completed","output":[$output],$USAGE}}"""

internal class ResponsesStreamTest {
    @get:Rule
    val models = ModelServerRule()

    private fun eventsOf(vararg events: String) = models.eventsOf(models.request(FORMAT), streamOf(*events))

    private fun failureOf(vararg events: String) = models.failureOf(FORMAT, streamOf(*events))

    @Test
    fun `reads the text and the call, and keeps the encrypted reasoning`() {
        val end =
            eventsOf(
                """{"type":"response.created","response":{"status":"in_progress","output":[]}}""",
                delta("I "),
                delta("look."),
                completed("$REASONING,$MESSAGE,$CALL"),
            ).finished()

        assertEquals("I look.", end.answer.text)
        val call = ToolCall(id = "call_1", name = "query_metrics", input = """{"query":"up"}""")
        assertEquals(listOf(call), end.answer.calls)
        assertEquals(JsonArray(listOf(REASONING, MESSAGE, CALL).map { it.toJsonObject()!! }), end.answer.raw)
        assertEquals(true to TokenUsage(input = 36, output = 87), end.isComplete to end.usage)
    }

    /** Some compatible servers give the parts only one by one. */
    @Test
    fun `takes the parts from their own events if the last one has none`() {
        val end = eventsOf(done(1, CALL), done(0, REASONING), completed("")).finished()

        assertEquals(JsonArray(listOf(REASONING, CALL).map { it.toJsonObject()!! }), end.answer.raw)
        assertEquals(listOf("call_1"), end.answer.calls.map { it.id })
    }

    @Test
    fun `the limit of the length gives an incomplete answer`() {
        val end =
            eventsOf(
                delta("I look."),
                """{"type":"response.incomplete","response":{"status":"incomplete",""" +
                    """"incomplete_details":{"reason":"max_output_tokens"},"output":[$MESSAGE]}}""",
            ).finished()

        assertEquals(false to null, end.isComplete to end.usage)
    }

    @Test
    fun `a refusal and the filter of the provider are no answer`() {
        val refusal = """{"type":"message","content":[{"type":"refusal","refusal":"Not this one."}]}"""
        val filtered =
            """{"type":"response.incomplete","response":{"status":"incomplete",""" +
                """"incomplete_details":{"reason":"content_filter"},"output":[]}}"""

        assertEquals(ModelFailure.Refused("Not this one."), failureOf(completed(refusal)))
        assertEquals(ModelFailure.Refused(null), failureOf(filtered))
    }

    @Test
    fun `a failed answer and an error have their reason`() {
        val error = { code: String -> """{"code":"$code","message":"Later"}""" }
        val expected =
            mapOf(
                "server_error" to ModelFailure.Server(status = 500, message = "Later"),
                "rate_limit_exceeded" to ModelFailure.LimitReached(null),
                "context_length_exceeded" to ModelFailure.ConversationTooLong,
            )

        expected.forEach { (code, failure) ->
            val failed = """{"type":"response.failed","response":{"status":"failed","error":${error(code)}}}"""
            assertEquals(code, failure, failureOf(failed))
            assertEquals(code, failure, failureOf("""{"type":"error",${error(code).drop(1)}"""))
        }
    }

    @Test
    fun `a stream without its last event is a broken connection`() {
        assertEquals(ModelFailure.Interrupted, failureOf(done(0, REASONING), done(1, CALL)))
    }
}
