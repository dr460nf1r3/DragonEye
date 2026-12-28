package org.dr460nf1r3.dragoneye.data.loki

import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

private const val RETRY = "level=warn msg=\"retry\" attempt="

class LokiAnswerParserTest {
    private val malformed = Outcome.Failure(StackError.Malformed("The answer is not the one of the Loki API"))

    @Test
    fun `puts the lines of all streams in one order, the newest first`() {
        val lines = lines(recorded("lines.json")).expectSuccess()

        val expected =
            listOf(
                "node" to 1_798_410_849L,
                "node" to 1_798_410_789L,
                "node" to 1_798_410_729L,
                "missing" to 1_798_410_669L,
                "missing" to 1_798_410_669L,
                "node" to 1_798_410_489L,
            )
        assertEquals(expected, lines.map { it.stream.labels["job"] to it.time.epochSecond })
        assertEquals(listOf("${RETRY}1", "${RETRY}2"), lines.slice(3..4).map { it.text })
    }

    @Test
    fun `keeps the three groups of labels apart`() {
        val lines = lines(recorded("lines.json")).expectSuccess()

        val expected =
            LogLine(
                time = Instant.ofEpochSecond(1_798_410_849),
                text = """{"level":"error","msg":"disk read failed","device":"/dev/vda1"}""",
                stream =
                    LogStream(
                        mapOf(
                            "instance" to "127.0.0.1:9100",
                            "job" to "node",
                            "level" to "error",
                            "service_name" to "node",
                        ),
                    ),
                metadata = mapOf("detected_level" to "error", "request_id" to "req-0002"),
                parsed = mapOf("attempt" to ""),
            )
        assertEquals(expected, lines.first())
        assertEquals(mapOf("attempt" to "2"), lines[4].parsed)
    }

    /** Loki leaves out the third value or a part of it when a line has no such labels. */
    @Test
    fun `reads all nanoseconds and a line without more labels`() {
        val time = Instant.ofEpochSecond(1_798_410_849, 123_456_789)
        val expected = LogLine(time = time, text = "a", stream = LogStream(emptyMap()))

        listOf("", ", {}").forEach { details ->
            val answer = streams("""{"stream": {}, "values": [["1798410849123456789", "a"$details]]}""")
            assertEquals(Outcome.Success(listOf(expected)), lines(answer))
        }
    }

    @Test
    fun `a query that gives samples is an error of the query`() {
        val expected = Outcome.Failure(StackError.QueryFailed("The query gives samples and no log lines"))

        assertEquals(expected, lines(recorded("samples.json")))
    }

    @Test
    fun `gives the names in the order of the alphabet, and none for an unknown label`() {
        val known = listOf("instance", "job", "level", "service_name")

        assertEquals(Outcome.Success(known), names(recorded("label-names.json")))
        assertEquals(Outcome.Success(emptyList<String>()), names(recorded("label-values-unknown.json")))
        assertEquals(Outcome.Success(listOf("a", "b")), names("""{"status": "success", "data": ["b", "a"]}"""))
    }

    /** The name is the key of a row in a list, and two equal keys stop the app. */
    @Test
    fun `a name that the server gives two times is there once`() {
        assertEquals(
            Outcome.Success(listOf("a", "b")),
            names("""{"status": "success", "data": ["b", "a", "b", "a"]}"""),
        )
    }

    /** The message of a JSON exception quotes the answer, and a log line must not get into an error. */
    @Test
    fun `an unexpected answer is an error without a part of the answer`() {
        val streams =
            listOf(
                """{"stream": {}, "values": [["secret", "secret"]]}""",
                """{"stream": {}, "values": [["1"]]}""",
                """{"stream": {}, "values": [["1", {"secret": 1}]]}""",
                """{"stream": {}, "values": [["1", "secret", "secret"]]}""",
                """{"secret": {}}""",
            )
        streams.forEach { assertEquals(it, malformed, lines(streams(it))) }
        listOf("<html>secret", "{}", "[]", "").forEach { answer ->
            assertEquals(answer, malformed, lines(answer))
            assertEquals(answer, malformed, names(answer))
        }
    }

    @Test
    fun `gives the text of Loki for a wrong query`() {
        val text = "parse error at line 1, col 6: syntax error: unexpected \$end, expecting STRING"
        val expected = Outcome.Failure(StackError.QueryFailed(text))

        assertEquals(expected, lines(recorded("syntax-error.txt"), status = 400))
        assertEquals(expected, names(recorded("syntax-error.txt"), status = 400))
    }

    /** The user cannot correct these with another query. */
    @Test
    fun `an error of Grafana and one without a text are errors of the server`() {
        val refused = """{"message": "Authentication to data source failed", "traceID": ""}"""
        val message = "Authentication to data source failed"

        assertEquals(Outcome.Failure(StackError.Server(400, message)), lines(refused, status = 400))
        listOf("", "\n", "{}").forEach {
            assertEquals(Outcome.Failure(StackError.Server(400, message = null)), lines(it, status = 400))
        }
    }

    private fun streams(stream: String) =
        """{"status": "success", "data": {"resultType": "streams", "result": [$stream]}}"""

    private fun lines(
        answer: String,
        status: Int = 200,
    ) = LokiAnswerParser.lines(ApiResponse(status, answer))

    private fun names(
        answer: String,
        status: Int = 200,
    ) = LokiAnswerParser.names(ApiResponse(status, answer))
}
