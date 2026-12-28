package org.dr460nf1r3.dragoneye.core.logs

import java.time.Instant
import java.util.Collections
import java.util.IdentityHashMap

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
        get() = state.hasOlder && (state.isCut || lines.size >= MAX_LINES || state.characters >= MAX_CHARACTERS)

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
        val sizes = new.sizes().runningFold(state.characters, Long::plus).drop(1)
        val fitting = sizes.count { it <= MAX_CHARACTERS }.coerceAtLeast(if (lines.isEmpty()) 1 else 0)
        val kept = new.take(fitting).take(MAX_LINES - lines.size)
        val isCut = kept.size < new.size
        val all = lines + kept
        val oldest = all.lastOrNull()?.time ?: query.range.start
        val isStuck = new.isEmpty() && !page.isLast
        val end = if (isStuck) oldest else oldest.plusNanos(1)
        val isAtStart = page.isLast || end <= query.range.start
        val following =
            State(
                lines = all,
                characters = sizes.getOrElse(kept.size - 1) { state.characters },
                end = end,
                isCut = isCut,
                hasOlder = isCut || !isAtStart,
                gaps = if (isStuck) gaps + all.size else gaps,
                permitted = if (page.limit < nextLimit) page.limit else state.permitted,
            )
        return LogPaging(query, following)
    }

    private data class State(
        val lines: List<LogLine> = emptyList(),
        val characters: Long = 0,
        /** The end of the next range. */
        val end: Instant,
        /** The last page has lines for which the list has no place. */
        val isCut: Boolean = false,
        val hasOlder: Boolean = true,
        val gaps: Set<Int> = emptySet(),
        /** The largest limit that the server permits, as far as an answer told it. */
        val permitted: Int = Int.MAX_VALUE,
    )

    public companion object {
        /** More lines need too much memory. */
        public const val MAX_LINES: Int = 10_000

        /** Loki can give lines with 256 KB, and 10,000 of them do not fit in the memory of a phone. */
        public const val MAX_CHARACTERS: Int = 16_000_000
    }
}

// The lines of a page share the labels of their stream, so these count with the first line. Another page has its own.
private fun List<LogLine>.sizes(): List<Long> {
    val counted = Collections.newSetFromMap<LogStream>(IdentityHashMap())
    return map { line ->
        val labels = if (counted.add(line.stream)) line.stream.labels.size() else 0
        line.text.length + line.metadata.size() + line.parsed.size() + labels
    }
}

private fun Map<String, String>.size(): Long = entries.sumOf { (name, value) -> name.length.toLong() + value.length }

// Two lines can be equal, for example after a `line_format`, so each of the shown lines removes one line only.
private fun List<LogLine>.without(shown: List<LogLine>): List<LogLine> {
    val left = shown.groupingBy { it }.eachCount().toMutableMap()
    return filter { line ->
        val count = left[line] ?: 0
        left[line] = count - 1
        count <= 0
    }
}
