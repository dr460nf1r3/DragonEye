package org.dr460nf1r3.dragoneye.core.diagram.trace

/**
 * Null if no span has a start. A span whose parent is missing has no parent.
 * Ported from public/app/features/explore/TraceView/components/model/transform-trace-data.tsx of Grafana 13.4.0
 * (Apache-2.0) and ported from public/app/features/explore/TraceView/components/selectors/trace.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
internal fun traceOf(spans: List<Span>): Trace? {
    val known = withOwnIds(spans.filter { it.start > 0 })
    val ids = known.mapTo(HashSet()) { it.id }
    val children = known.sortedBy { it.start }.groupBy { span -> span.references.firstOrNull()?.takeIf(ids::contains) }
    val rows = rowsOf(children)
    return rootOf(rows.map { it.span })?.let { Trace(rows = rows, root = it) }
}

private fun withOwnIds(spans: List<Span>): List<Span> {
    val counts = HashMap<String, Int>()
    return spans.map { span ->
        val count = counts.merge(span.id, 1, Int::plus) ?: 1
        if (count == 1) span else span.copy(id = "${span.id}_${count - 1}")
    }
}

// A trace can be deeper than the stack of a thread, so this does not call itself.
private fun rowsOf(children: Map<String?, List<Span>>): List<TraceRow> {
    val rows = mutableListOf<TraceRow>()
    val open = ArrayDeque<Int>()
    val next = ArrayDeque(children[null].orEmpty().asReversed().map { it to 0 })
    while (next.isNotEmpty()) {
        val (span, depth) = next.removeLast()
        while (open.size > depth) rows.closeAt(open.removeLast())
        open += rows.size
        val below = children[span.id].orEmpty()
        rows += TraceRow(span = span, depth = depth, childCount = below.size, end = 0)
        below.asReversed().forEach { next += it to depth + 1 }
    }
    open.forEach(rows::closeAt)
    return rows
}

private fun MutableList<TraceRow>.closeAt(row: Int) {
    this[row] = this[row].copy(end = size)
}

/**
 * The span that names the trace.
 * Ported from public/app/features/explore/TraceView/components/model/trace-viewer.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun rootOf(spans: List<Span>): Span? {
    val ids = spans.mapTo(HashSet()) { it.id }
    return spans
        .filter { span -> span.references.none(ids::contains) }
        .minWithOrNull(compareBy({ it.references.size }, { it.start }))
}
