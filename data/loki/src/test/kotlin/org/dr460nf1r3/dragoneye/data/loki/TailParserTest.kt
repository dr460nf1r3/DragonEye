package org.dr460nf1r3.dragoneye.data.loki

import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.StreamEnd
import org.dr460nf1r3.dragoneye.core.auth.StreamEvent
import org.dr460nf1r3.dragoneye.core.logs.DroppedLines
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.logs.LogTail
import org.dr460nf1r3.dragoneye.core.logs.TailEnd
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class TailParserTest {
    @Test
    fun `reads the lines and counts the dropped ones from the oldest`() {
        val message =
            """
            {"streams": [{"stream": {"job": "node"}, "values": [
                ["1798410849000000001", "a", {"structuredMetadata": {"id": "1"}, "parsed": {"attempt": "2"}}],
                ["1798410849000000002", "b", {}]
            ]}],
            "dropped_entries": [
                {"timestamp": "1798410849000000009", "labels": {"job": "node"}},
                {"timestamp": "1798410849000000005", "labels": "{job=\"node\"}"}
            ]}
            """.trimIndent()

        val second = Instant.ofEpochSecond(1_798_410_849)
        val stream = LogStream(mapOf("job" to "node"))
        val older =
            LogLine(
                time = second.plusNanos(1),
                text = "a",
                stream = stream,
                metadata = mapOf("id" to "1"),
                parsed = mapOf("attempt" to "2"),
            )
        val newer = LogLine(time = second.plusNanos(2), text = "b", stream = stream)
        val dropped = DroppedLines(count = 2, since = second.plusNanos(5))
        assertEquals(LogTail.Lines(listOf(newer, older), dropped), TailParser.read(StreamEvent.Message(message)))
    }

    @Test
    fun `a message without dropped lines has null for them`() {
        val message = """{"streams": [], "dropped_entries": null}"""

        assertEquals(LogTail.Lines(emptyList()), TailParser.read(StreamEvent.Message(message)))
    }

    @Test
    fun `each reason of the server has its meaning`() {
        val onlyLines = "only log selector is supported"
        val expected =
            mapOf(
                closed("reached tail max duration limit") to TailEnd.TimeIsUp,
                closed("max concurrent tail requests limit exceeded, count > limit (10 > 10)") to TailEnd.TooManyTails,
                closed(onlyLines) to TailEnd.Failed(StackError.QueryFailed(onlyLines)),
                closed("no ring") to TailEnd.Failed(StackError.Server(1011, "no ring")),
                closed("") to TailEnd.Failed(StackError.Server(1011, message = null)),
                StreamEnd.Closed(code = 1001, reason = "") to TailEnd.Failed(StackError.Unreachable),
                refused(400, "Bad Request\n") to TailEnd.NoWebSocket,
                refused(200, "<html>") to TailEnd.NoWebSocket,
                refused(400, "parse error at line 1\n") to
                    TailEnd.Failed(StackError.QueryFailed("parse error at line 1")),
                StreamEnd.Failed(StackError.SignedOut) to TailEnd.Failed(StackError.SignedOut),
            )

        expected.forEach { (end, reason) ->
            assertEquals("$end", LogTail.Ended(reason), TailParser.read(StreamEvent.Ended(end)))
        }
    }

    private fun closed(reason: String) = StreamEnd.Closed(code = 1011, reason = reason)

    private fun refused(
        status: Int,
        body: String,
    ) = StreamEnd.Refused(ApiResponse(status, body))
}
