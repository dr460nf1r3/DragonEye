package org.dr460nf1r3.dragoneye.core.diagram.trace

/** The [rows] have each span after its parent, and spans with the same parent in the order of their start. */
internal class Trace(
    val rows: List<TraceRow>,
    val root: Span,
) {
    /** All times are in milliseconds. */
    val start: Double = rows.minOf { it.span.start }
    val duration: Double = rows.maxOf { it.span.end } - start

    private val errors = rows.runningFold(0) { sum, row -> if (row.span.isError) sum + 1 else sum }

    /** The number of the errors after the first [count] rows. */
    fun errorsAfter(count: Int): Int = errors.last() - errors[count]

    /** The rows without the ones below a [closed] span, or all rows with one of the words of a [search]. */
    fun shown(
        closed: Set<String>,
        search: String,
    ): List<TraceRow> {
        if (search.isNotBlank()) return rows.filter { it.span.matches(search) }
        return buildList {
            var row = 0
            while (row < rows.size) {
                val current = rows[row]
                add(current)
                row = if (current.span.id in closed) current.end else row + 1
            }
        }
    }
}
