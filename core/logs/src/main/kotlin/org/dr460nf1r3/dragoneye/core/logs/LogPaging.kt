package org.dr460nf1r3.dragoneye.core.logs

import java.time.Instant

/**
 * The lines of a query that a list shows, and the way to the older ones. Send [next] to a [LogSource], and give its
 * page to [with].
 *
 * The end of a range is not in the range, so the next page ends one nanosecond after the oldest line. It then has the
 * other lines with this time, and also the ones that the list already shows, which [with] leaves out.
 */
public class LogPaging private constructor(
    private val query: LogQuery,
    private val state: State,
) {
    /** The newest line is the first one. */
    public val lines: List<LogLine>
        get() = state.lines

    /**
     * Lines can be missing, because one time has as many lines as the server gives in one page, or more. The next page
     * would have the same lines again, so the list continues with the lines before this time. Each number is the number
     * of [lines] above such a place.
     */
    public val gaps: Set<Int>
        get() = state.gaps

    public val hasGap: Boolean
        get() = gaps.isNotEmpty()

    /** The range has older lines, but the list has no place for them. */
    public val isFull: Boolean
        get() = state.hasOlder && lines.size >= MAX_LINES

    private val repeated: List<LogLine>
        get() = lines.takeLastWhile { it.time < state.end }

    // Without room for the repeated lines, a page with a small limit has no new line.
    private val nextLimit: Int
        get() = (query.limit + repeated.size).coerceAtMost(state.permitted)

    /** Asks for the next older lines. Null if there are none, or if the list is full. */
    public val next: LogQuery?
        get() =
            query
                .takeIf { state.hasOlder && !isFull }
                ?.copy(range = query.range.copy(end = state.end), limit = nextLimit)

    public constructor(query: LogQuery) : this(query, State(end = query.range.end))

    /** Adds the answer to [next]. */
    public fun with(page: LogPage): LogPaging {
        val new = page.lines.without(repeated)
        val all = lines + new
        val oldest = all.lastOrNull()?.time ?: query.range.start
        val isStuck = new.isEmpty() && !page.isLast
        val end = if (isStuck) oldest else oldest.plusNanos(1)
        val isAtStart = page.isLast || end <= query.range.start
        val following =
            State(
                lines = all.take(MAX_LINES),
                end = end,
                hasOlder = all.size > MAX_LINES || !isAtStart,
                gaps = if (isStuck) gaps + all.size else gaps,
                permitted = if (page.limit < nextLimit) page.limit else state.permitted,
            )
        return LogPaging(query, following)
    }

    private data class State(
        val lines: List<LogLine> = emptyList(),
        /** The end of the next range. */
        val end: Instant,
        val hasOlder: Boolean = true,
        val gaps: Set<Int> = emptySet(),
        /** The largest limit that the server permits, as far as an answer told it. */
        val permitted: Int = Int.MAX_VALUE,
    )

    public companion object {
        /** More lines need too much memory. */
        public const val MAX_LINES: Int = 10_000
    }
}

// Two lines can be equal, for example after a `line_format`, so each of the shown lines removes one line only.
private fun List<LogLine>.without(shown: List<LogLine>): List<LogLine> {
    val left = shown.groupingBy { it }.eachCount().toMutableMap()
    return filter { line ->
        val count = left[line] ?: 0
        left[line] = count - 1
        count <= 0
    }
}
