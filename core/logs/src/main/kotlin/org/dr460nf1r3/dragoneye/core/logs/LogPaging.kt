package org.dr460nf1r3.dragoneye.core.logs

import org.dr460nf1r3.dragoneye.core.logs.LogGap.Reason
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Duration
import java.time.Instant
import java.util.Collections
import java.util.IdentityHashMap

/**
 * The lines of a query that a list shows, and the way to the next ones, which are older or newer as the direction of
 * the query says. Send [next] to a [LogSource], and give its page to [with].
 *
 * The start of a range is in the range and its end is not, so the next older page ends one nanosecond after the oldest
 * line, and the next newer one starts at the newest line. It then has the other lines with this time, and also the ones
 * that the list already shows, which [with] leaves out.
 *
 * A live tail adds the lines after the range with [withNewer] to a query that goes backward.
 */
public class LogPaging private constructor(
    private val query: LogQuery,
    private val capacity: LogCapacity,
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

    /** The range has more lines, but the list has no place for them. */
    public val isFull: Boolean
        get() =
            state.rest != null &&
                (state.isCut || lines.size >= capacity.lines || state.characters >= capacity.characters)

    private val isForward: Boolean
        get() = query.direction == LogQuery.Direction.FORWARD

    private val repeated: List<LogLine>
        get() {
            val (start, end) = state.rest ?: return emptyList()
            return if (isForward) lines.takeWhile { it.time >= start } else lines.takeLastWhile { it.time < end }
        }

    // Without room for the repeated lines, a page with a small limit has no new line.
    private val nextLimit: Int
        get() = (query.limit + repeated.size).coerceAtMost(state.permitted)

    /** Asks for the next lines. Null if there are none, or if the list is full. */
    public val next: LogQuery?
        get() = state.rest?.takeUnless { isFull }?.let { query.copy(range = it, limit = nextLimit) }

    public constructor(query: LogQuery, capacity: LogCapacity = LogCapacity.WHOLE) :
        this(query, capacity, State(rest = query.range))

    /**
     * Adds the answer to [next]. If one time has as many lines as the server gives in one page, the next page would
     * have the same lines again. The list then continues with the lines behind this time, and [gaps] has the place.
     */
    public fun with(page: LogPage): LogPaging {
        val new = page.newLines()
        val sizes = new.sizes().runningFold(state.characters, Long::plus).drop(1)
        val fitting = sizes.count { it <= capacity.characters }.coerceAtLeast(if (lines.isEmpty()) 1 else 0)
        val kept = new.take(fitting).take(capacity.lines - lines.size)
        val isCut = kept.size < new.size
        val all = if (isForward) kept.asReversed() + lines else lines + kept
        val isStuck = new.isEmpty() && !page.isLast
        val border = borderOf(all, isStuck)
        val following =
            State(
                lines = all,
                characters = sizes.getOrElse(kept.size - 1) { state.characters },
                rest = border?.takeIf { isCut || !page.isLast }?.let(::rangeBehind),
                isCut = isCut,
                marks = state.marks + listOfNotNull(border?.takeIf { isStuck }?.let { Mark(it, Reason.SameTime) }),
                permitted = if (page.limit < nextLimit) page.limit else state.permitted,
            )
        return LogPaging(query, capacity, following)
    }

    // The first one is next to the lines that are already there.
    private fun LogPage.newLines(): List<LogLine> =
        lines.without(repeated).let { if (isForward) it.asReversed() else it }

    // Where the next range meets the lines of the list. It has the time of the last line again, unless the list is stuck.
    private fun borderOf(
        all: List<LogLine>,
        isStuck: Boolean,
    ): Instant? =
        if (isForward) {
            all.firstOrNull()?.run { if (isStuck) time.plusNanos(1) else time }
        } else {
            all.lastOrNull()?.run { if (isStuck) time else time.plusNanos(1) }
        }

    private fun rangeBehind(border: Instant): TimeRange? {
        val (start, end) = query.range
        return if (isForward) {
            border.takeIf { it < end }?.let { TimeRange(it, end) }
        } else {
            border.takeIf { it > start }?.let { TimeRange(start, it) }
        }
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
        val skipped = oldest?.takeIf { newer.isFull }?.let { Mark(it, Reason.Skipped) }
        return merged(newer.lines, state.marks + newer.state.marks + listOfNotNull(skipped))
    }

    private fun merged(
        newer: List<LogLine>,
        marks: List<Mark>,
    ): LogPaging {
        val all = (missing(newer) + lines).sortedByDescending { it.time }
        val sizes = all.sizes().runningFold(0L, Long::plus).drop(1)
        val kept =
            all
                .take(
                    sizes.count { it <= capacity.characters }.coerceIn(minimumValue = 1, maximumValue = capacity.lines),
                )
        val isCut = kept.size < all.size
        val oldest = kept.lastOrNull()?.time
        return LogPaging(
            query,
            capacity,
            state.copy(
                lines = kept,
                characters = sizes.getOrElse(kept.size - 1) { 0 },
                rest = if (isCut) borderOf(kept, isStuck = false)?.let(::rangeBehind) else state.rest,
                isCut = state.isCut || isCut,
                marks = if (isCut) marks.filter { oldest != null && it.time >= oldest } else marks,
            ),
        )
    }

    private data class Mark(
        val time: Instant,
        val reason: Reason,
    )

    private data class State(
        val lines: List<LogLine> = emptyList(),
        val characters: Long = 0,
        /** The range of the next page. Null if it has no more lines. */
        val rest: TimeRange?,
        /** The last page has lines for which the list has no place. */
        val isCut: Boolean = false,
        val marks: List<Mark> = emptyList(),
        /** The largest limit that the server permits, as far as an answer told it. */
        val permitted: Int = Int.MAX_VALUE,
    )

    public companion object {
        // A log that is too fast loses lines again and again, and a notice for each time would fill the list.
        private val ONE_NOTICE = Duration.ofSeconds(10)

        /** An empty list for the lines of a live tail. It has nothing older before it is full. */
        public fun forTail(query: LogQuery): LogPaging = LogPaging(query, LogCapacity.WHOLE, State(rest = null))

        private fun List<Mark>.with(dropped: DroppedLines): List<Mark> {
            val open =
                find { it.reason is Reason.Dropped && dropped.since in it.time..<it.time + ONE_NOTICE }
            val before = (open?.reason as? Reason.Dropped)?.count ?: 0
            val mark = Mark(open?.time ?: dropped.since, Reason.Dropped(before + dropped.count))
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
