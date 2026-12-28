package org.dr460nf1r3.dragoneye.core.diagram.trace

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The first cases are ported from public/app/features/explore/TraceView/utils/transform.test.ts of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
class SpanReaderTest {
    @Test
    fun `a row is a span`() {
        val span =
            read(
                fieldOf("spanID", listOf("span1")),
                fieldOf("operationName", listOf("operation1")),
                fieldOf("startTime", 1.5),
                fieldOf("duration", 0.25),
                fieldOf("kind", listOf("server")),
                fieldOf("tags", listOf("""[{"key": "key1", "value": "value1"}]""")),
            )?.single()

        assertEquals(
            Span(
                id = "span1",
                operation = "operation1",
                service = "",
                start = 1.5,
                duration = 0.25,
                kind = "server",
                attributes = listOf(Attribute(name = "key1", value = "value1")),
            ),
            span,
        )
    }

    @Test
    fun `there is no trace if a span has no ID`() {
        assertNull(read(fieldOf("operationName", listOf("operation1"))))
        assertNull(read(fieldOf("spanID", listOf("a", ""))))
    }

    @Test
    fun `a service can have a namespace`() {
        val names = fieldOf("serviceName", listOf("cart", "cart"))
        val spaces = fieldOf("serviceNamespace", listOf("production", null))

        val spans = read(fieldOf("spanID", listOf("a", "b")), names, spaces).orEmpty()

        assertEquals(listOf("production/cart", "cart"), spans.map { it.service })
    }

    @Test
    fun `the parent is the first reference`() {
        val links = """[{"spanID": "x", "traceID": "t"}, {"spanID": "y"}]"""

        val spans =
            read(
                fieldOf("spanID", listOf("a", "b", "c")),
                fieldOf("parentSpanID", listOf("p", null, "")),
                fieldOf("references", listOf(links, links, null)),
            ).orEmpty()

        assertEquals(listOf(listOf("p", "x", "y"), listOf("x", "y"), emptyList()), spans.map { it.references })
    }

    @Test
    fun `an event has its name, its time and its fields`() {
        val logs =
            """
            [{"timestamp": 12.5, "name": "exception", "fields": [{"key": "b", "value": {"c": 1}}, {"key": "a", "value": 7}]},
             {"timestamp": 13, "fields": []}]
            """.trimIndent()

        val events = read(fieldOf("spanID", listOf("a")), fieldOf("logs", listOf(logs))).orEmpty().flatMap { it.events }

        val fields = listOf(Attribute(name = "b", value = """{"c":1}"""), Attribute(name = "a", value = "7"))
        assertEquals(
            listOf(
                SpanEvent(name = "exception", time = 12.5, attributes = fields),
                SpanEvent(name = "", time = 13.0, attributes = emptyList()),
            ),
            events,
        )
    }

    /** Ported from public/app/features/explore/TraceView/components/model/transform-trace-data.test.ts (Apache-2.0). */
    @Test
    fun `the attributes are in the order of their names, and each one is there once`() {
        val tags =
            """
            [{"key": "b.ip", "value": "8.8.4.4"}, {"key": "http.Status_code", "value": "200"},
             {"key": "b.ip", "value": "8.8.4.4"}, {"key": "a.ip", "value": "8.8.8.8"},
             {"key": "http.message", "value": "ok"}, {"key": "b.ip", "value": "8.8.8.8"}]
            """.trimIndent()

        val span = read(fieldOf("spanID", listOf("a")), fieldOf("tags", listOf(tags))).orEmpty().single()

        assertEquals(
            listOf(
                "a.ip" to "8.8.8.8",
                "b.ip" to "8.8.4.4",
                "b.ip" to "8.8.8.8",
                "http.message" to "ok",
                "http.Status_code" to "200",
            ),
            span.attributes.map { it.name to it.value },
        )
    }

    @Test
    fun `texts that are not a list are ignored`() {
        val spans =
            listOf("not a list", "[", "{}", """[7, {"value": 1}]""").map { text ->
                read(fieldOf("spanID", listOf("a")), fieldOf("tags", listOf(text)), fieldOf("logs", listOf(text)))
                    .orEmpty()
                    .single()
            }

        assertEquals(List(4) { 0 }, spans.map { it.attributes.size })
        assertEquals(listOf(0, 0, 0, 1), spans.map { it.events.size })
    }

    @Test
    fun `a time field has milliseconds too`() {
        val span = read(fieldOf("spanID", listOf("a")), fieldOf("startTime", Column.Times(listOf(1_700L))))?.single()

        assertEquals(1_700.0, span?.start)
    }

    private fun read(vararg fields: Field) = spansOf(Frame(refId = "A", name = null, fields = fields.toList()))
}
