package org.dr460nf1r3.dragoneye.core.logs

import java.time.Duration
import java.time.Instant
import java.util.Collections
import java.util.IdentityHashMap

/**
 * The lines of a query that a list shows, and the way to the older ones. Send [next] to a [LogSource], and give its
 * page to [with].
 *
 * The end of a range is not in the range, so the next page ends one nanosecond after the oldest line. It then has the
 * other lines with this time, and also the ones that the list already shows, which [with] leaves out.
 *
 * A live tail adds the lines after the range with [withNewer].
 */
public class LogPaging private constructor(
    private val query: LogQuery,
    private val state: State,
) {
    /** The newest line is the first one. */
    public val lines: List<LogLine>
        get() = state.lines

    /** The places where lines can be missing, the newest one first. */
    public val gaps: List<LogGap> by lazy {
        state.marks.sortedByDescending { it.time }.map { (time, reason) ->
            LogGap(above = lines.countFrom(time), time = time, reason = reason)
        }
    }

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

    /**
     * Adds the answer to [next]. If one time has as many lines as the server gives in one page, the next page would
     * have the same lines again. The list then continues with the lines before this time, and [gaps] has the place.
     */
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
                marks = if (isStuck) state.marks + Mark(oldest, LogGap.Reason.SameTime) else state.marks,
                permitted = if (page.limit < nextLimit) page.limit else state.permitted,
            )
        return LogPaging(query, following)
    }

    /** The ones of the [newer] lines that this list does not have. Lines can be equal, so they are counted. */
    public fun missing(newer: List<LogLine>): List<LogLine> {
        val oldest = newer.minOfOrNull { it.time } ?: return newer
        return newer.without(lines.take(lines.countFrom(oldest)))
    }

    /**
     * Adds lines of a live tail in any order, also late ones, and leaves out those that the list already has. The
     * oldest lines go when the list has no place for all of them.
     */
    public fun withNewer(
        newer: List<LogLine>,
        dropped: List<DroppedLines> = emptyList(),
    ): LogPaging = merged(newer, dropped.fold(state.marks) { marks, next -> marks.with(next) })

    /**
     * Adds the list of another range. If that one is full, lines are missing between the two, and [gaps] has the place.
     */
    public fun withNewer(newer: LogPaging): LogPaging {
        val oldest = newer.lines.lastOrNull()?.time
        val skipped = oldest?.takeIf { newer.isFull }?.let { Mark(it, LogGap.Reason.Skipped) }
        return merged(newer.lines, state.marks + newer.state.marks + listOfNotNull(skipped))
    }

    private fun merged(
        newer: List<LogLine>,
        marks: List<Mark>,
    ): LogPaging {
        val all = (missing(newer) + lines).sortedByDescending { it.time }
        val sizes = all.sizes().runningFold(0L, Long::plus).drop(1)
        val kept = all.take(sizes.count { it <= MAX_CHARACTERS }.coerceIn(minimumValue = 1, maximumValue = MAX_LINES))
        val isCut = kept.size < all.size
        val oldest = kept.lastOrNull()?.time
        return LogPaging(
            query,
            state.copy(
                lines = kept,
                characters = sizes.getOrElse(kept.size - 1) { 0 },
                end = if (isCut && oldest != null) oldest.plusNanos(1) else state.end,
                isCut = state.isCut || isCut,
                hasOlder = state.hasOlder || isCut,
                marks = if (isCut) marks.filter { oldest != null && it.time >= oldest } else marks,
            ),
        )
    }

    private data class Mark(
        val time: Instant,
        val reason: LogGap.Reason,
    )

    private data class State(
        val lines: List<LogLine> = emptyList(),
        val characters: Long = 0,
        /** The end of the next range. */
        val end: Instant,
        /** The last page has lines for which the list has no place. */
        val isCut: Boolean = false,
        val hasOlder: Boolean = true,
        val marks: List<Mark> = emptyList(),
        /** The largest limit that the server permits, as far as an answer told it. */
        val permitted: Int = Int.MAX_VALUE,
    )

    public companion object {
        /** More lines need too much memory. */
        public const val MAX_LINES: Int = 10_000

        /** Loki can give lines with 256 KB, and 10,000 of them do not fit in the memory of a phone. */
        public const val MAX_CHARACTERS: Int = 16_000_000

        // A log that is too fast loses lines again and again, and a notice for each time would fill the list.
        private val ONE_NOTICE = Duration.ofSeconds(10)

        /** An empty list for the lines of a live tail. It has nothing older before it is full. */
        public fun forTail(query: LogQuery): LogPaging =
            LogPaging(query, State(end = query.range.end, hasOlder = false))

        private fun List<Mark>.with(dropped: DroppedLines): List<Mark> {
            val open =
                find { it.reason is LogGap.Reason.Dropped && dropped.since in it.time..<it.time + ONE_NOTICE }
            val before = (open?.reason as? LogGap.Reason.Dropped)?.count ?: 0
            val mark = Mark(open?.time ?: dropped.since, LogGap.Reason.Dropped(before + dropped.count))
            return minus(setOfNotNull(open)) + mark
        }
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

// The newest line is the first one.
private fun List<LogLine>.countFrom(time: Instant): Int {
    val place = binarySearch { line -> if (line.time >= time) -1 else 1 }
    return -place - 1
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
