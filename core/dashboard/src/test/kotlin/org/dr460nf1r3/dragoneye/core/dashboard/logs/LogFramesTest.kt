package org.dr460nf1r3.dragoneye.core.dashboard.logs

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.result
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.testing.fakes.logFrame
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class LogFramesTest {
    private val second = 1_798_372_800L

    @Test
    fun `reads the line, its time with nanoseconds and the three groups of its labels`() {
        val labels = """{"job": "node", "request_id": "7f", "status": "500"}"""
        val types = """{"job": "I", "request_id": "S", "status": "P"}"""
        val frame =
            logFrame(
                "disk full" to second * NANOSECONDS + 123_456_789,
                labels = labels,
                types = types,
            )

        val expected =
            LogLine(
                time = Instant.ofEpochSecond(second, 123_456_789),
                text = "disk full",
                stream = LogStream(mapOf("job" to "node")),
                metadata = mapOf("request_id" to "7f"),
                parsed = mapOf("status" to "500"),
            )
        assertEquals(listOf(expected), dataOf(frame).logLines())
    }

    @Test
    fun `puts the lines of all queries together, the newest first`() {
        val first = logFrame("a3" to second * NANOSECONDS + 3, "a1" to second * NANOSECONDS + 1)
        val other = logFrame("b2" to second * NANOSECONDS + 2, "b1" to second * NANOSECONDS + 1, refId = "B")

        assertEquals(listOf("a3", "b2", "a1", "b1"), dataOf(first, other).logLines().map { it.text })
    }

    /** The answer without the types of the labels, and the names of the newer format of Grafana. */
    @Test
    fun `reads the other forms of a frame with lines`() {
        val milliseconds = second * MILLISECONDS + 5
        val stream = mapOf("job" to "node")
        val expected = LogLine(Instant.ofEpochMilli(milliseconds), "x", LogStream(stream))
        val times = field("timestamp", Column.Times(listOf(milliseconds)))
        val newer = listOf(times, field("body", texts("x")), field("labels", texts("""{"job": "node"}""")))
        val labelsFirst = listOf(field("labels", texts("""{"job": "node"}""")), field("id", texts("1")), times)

        listOf(
            newer,
            labelsFirst + field("Line", texts("x")),
            listOf(times, field("Line", texts("x")).copy(labels = stream)),
        ).forEach { fields ->
            assertEquals(listOf(expected), dataOf(Frame("A", name = null, fields = fields)).logLines())
        }
    }

    @Test
    fun `keeps a line when its labels are not readable`() {
        val times = logFrame("x" to second * NANOSECONDS, labels = "{", types = "[]")

        assertEquals(listOf(LogStream(emptyMap())), dataOf(times).logLines().map { it.stream })
        val nested = logFrame("x" to second * NANOSECONDS, labels = """{"a": {"b": 1}, "c": null}""", types = "{}")
        val labels = mapOf("a" to """{"b":1}""", "c" to "null")
        assertEquals(listOf(labels), dataOf(nested).logLines().map { it.stream.labels })
    }

    @Test
    fun `a result without lines gives none`() {
        assertEquals(emptyList<LogLine>(), result(1.0).logLines())
        assertEquals(emptyList<LogLine>(), dataOf(Frame("A", null, listOf(field("Line", texts("x"))))).logLines())
    }

    @Test
    fun `a line has the data source of its query`() {
        val first = logFrame("same" to second * NANOSECONDS, "a" to second * NANOSECONDS + 1)
        val other = logFrame("same" to second * NANOSECONDS + 1, refId = "B")
        val data = dataOf(first, other)
        val queries = listOf("A" to "loki", "B" to "loki-2").map { (refId, source) -> linesOf(refId, source) }

        val sources = data.logLines().associate { "${it.text} ${it.time.nano}" to data.sourceOf(it, queries) }

        assertEquals(mapOf("a 1" to "loki", "same 1" to "loki-2", "same 0" to "loki"), sources)
        val unknown = data.logLines().first().copy(text = "gone")
        assertEquals("loki-2", data.sourceOf(unknown, queries.drop(1)))
        assertEquals(null, data.sourceOf(unknown, emptyList()))
    }

    private fun linesOf(
        refId: String,
        source: String,
    ) = PanelLogs
        .Lines(refId = refId, expression = "{}", source = source, window = TimeWindow(from = "now-1h", to = "now"))

    private fun dataOf(vararg frames: Frame) = PanelData(frames.toList(), errors = emptyMap())

    private fun texts(vararg values: String) = Column.Texts(values.toList())

    private fun field(
        name: String,
        column: Column,
    ) = Field(name = name, labels = emptyMap(), displayName = null, column = column)

    private companion object {
        const val NANOSECONDS = 1_000_000_000L
        const val MILLISECONDS = 1_000L
    }
}
