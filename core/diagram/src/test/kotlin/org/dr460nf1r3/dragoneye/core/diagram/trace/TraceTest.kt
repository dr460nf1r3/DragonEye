package org.dr460nf1r3.dragoneye.core.diagram.trace

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.measureTime

/**
 * Some cases are ported
 * from public/app/features/explore/TraceView/components/model/find-trace-name.test.ts of Grafana 13.4.0 (Apache-2.0),
 * others are ported
 * from public/app/features/explore/TraceView/components/model/transform-trace-data.test.ts
 * of Grafana 13.4.0 (Apache-2.0).
 */
class TraceTest {
    @Test
    fun `children are below their parent in the order of their start`() {
        val trace =
            read(
                spanOf("late", parent = "root", start = 100),
                spanOf("early", parent = "root", start = 5),
                spanOf("leaf", parent = "early", start = 7),
                spanOf("root", start = 1, duration = 200),
            )

        assertEquals(listOf("root", "early", "leaf", "late"), trace.rows.map { it.span.id })
        assertEquals(listOf(0, 1, 2, 1), trace.rows.map { it.depth })
        assertEquals(listOf(2, 1, 0, 0), trace.rows.map { it.childCount })
        assertEquals(listOf(4, 3, 3, 4), trace.rows.map { it.end })
    }

    @Test
    fun `a trace lasts from its first start to its last end`() {
        val trace = read(spanOf("a", start = 40, duration = 200), spanOf("b", start = 30, duration = 90))

        assertEquals(30.0, trace.start, 0.0)
        assertEquals(210.0, trace.duration, 0.0)
    }

    @Test
    fun `a span whose parent is missing has no parent`() {
        val trace = read(spanOf("a", start = 1), spanOf("b", parent = "gone", start = 2))

        assertEquals(listOf(0, 0), trace.rows.map { it.depth })
    }

    @Test
    fun `equal IDs get a number, and a span without a start is left out`() {
        val trace = read(spanOf("a", start = 1), spanOf("a", start = 2), spanOf("a", start = 3), spanOf("b"))

        assertEquals(listOf("a", "a_1", "a_2"), trace.rows.map { it.span.id })
    }

    @Test
    fun `a number never makes the ID of another span`() {
        val trace = read(spanOf("a", start = 1), spanOf("a", start = 2), spanOf("a_1", start = 3))

        assertEquals(listOf("a", "a_2", "a_1"), trace.rows.map { it.span.id })
    }

    @Test
    fun `there is no trace without a span that has a start`() {
        assertNull(traceOf(emptyList()))
        assertNull(traceOf(listOf(spanOf("a"))))
        assertNull(traceOf(listOf(spanOf("a", parent = "b", start = 1), spanOf("b", parent = "a", start = 1))))
    }

    @Test
    fun `the name comes from the first span without a parent`() {
        val loop = listOf(spanOf("1", parent = "2"), spanOf("2", parent = "3"), spanOf("3", parent = "1"))
        val twoRoots =
            listOf(
                spanOf("1", parent = "3", start = 200),
                spanOf("2", parent = "missing", start = 100),
                spanOf("3", parent = "missing", start = 50),
            )
        val oneWithoutParent = twoRoots.map { if (it.id == "2") it.copy(references = emptyList()) else it }

        assertNull(rootOf(loop))
        assertEquals("3", rootOf(twoRoots)?.id)
        assertEquals("2", rootOf(oneWithoutParent)?.id)
    }

    @Test
    fun `the spans below a closed one are not in the list`() {
        val trace = nested()

        assertEquals(listOf("root", "a", "b"), ids(trace.shown(closed = setOf("a"), search = "")))
        assertEquals(listOf("root"), ids(trace.shown(closed = setOf("root", "a"), search = " ")))
    }

    @Test
    fun `a search also finds spans that are closed`() {
        assertEquals(listOf("leaf"), ids(nested().shown(closed = setOf("root"), search = "LEA")))
    }

    @Test
    fun `an error has the status or an attribute`() {
        val span = spanOf("a")

        fun with(value: String) = span.copy(attributes = listOf(Attribute(name = "error", value = value)))

        val spans = listOf(span, span.copy(statusCode = 1), span.copy(statusCode = 2), with("true"), with("false"))

        assertEquals(listOf(false, false, true, true, false), spans.map { it.isError })
    }

    @Test
    fun `the largest trace is ready before a user sees a stop`() {
        val spans =
            List(20_000) { row ->
                val parent = if (row % 3 == 0) row - 1 else row / 2
                spanOf("$row", parent = "$parent".takeIf { row > 0 }, start = row + 1)
            }
        checkNotNull(traceOf(spans)).shown(emptySet(), search = "none")

        val time = measureTime { checkNotNull(traceOf(spans)).shown(emptySet(), search = "none") }

        assertTrue("$time", time.inWholeMilliseconds < 400)
    }

    private fun nested() =
        read(
            spanOf("root", start = 1),
            spanOf("a", parent = "root", start = 2),
            spanOf("leaf", parent = "a", start = 3),
            spanOf("b", parent = "root", start = 4),
        )

    private fun ids(rows: List<TraceRow>) = rows.map { it.span.id }

    private fun read(vararg spans: Span) = checkNotNull(traceOf(spans.toList()))
}
