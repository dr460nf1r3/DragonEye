package org.dr460nf1r3.dragoneye.core.logs.surrounding

import org.dr460nf1r3.dragoneye.core.logs.LogGap
import org.dr460nf1r3.dragoneye.core.logs.LogPaging
import org.dr460nf1r3.dragoneye.core.logs.LogQuery.Direction
import org.dr460nf1r3.dragoneye.core.logs.line.KeyedLine
import org.dr460nf1r3.dragoneye.core.logs.line.withKeys
import org.dr460nf1r3.dragoneye.core.model.TimeRange

/**
 * The lines around a line. The [older] ones start with the time of this line and have each line with this time, and
 * the [newer] ones start one nanosecond later. No line can thus be in both of them or between them.
 */
public class SurroundingLines(
    private val place: LinePlace,
    /** The LogQL that asks for the stream. */
    public val selector: String,
    public val newer: LogPaging,
    public val older: LogPaging,
    /** True if the range of the [newer] lines ends at the current time, and not at the end of [SurroundingRuns.REACH]. */
    public val isUntilNow: Boolean,
) {
    /** The newest line is the first one. A new page at one of the ends does not change a key. */
    public val lines: List<KeyedLine> =
        newer.lines
            .asReversed()
            .withKeys()
            .asReversed() + older.lines.withKeys()

    public val gaps: List<LogGap> =
        newer.gaps + older.gaps.map { it.copy(above = it.above + newer.lines.size) }

    private val openIndex: Int? =
        older.lines
            .takeWhile { it.time == place.time }
            .withIndex()
            .maxByOrNull { (_, line) -> place.likeness(line) }
            ?.let { newer.lines.size + it.index }

    /** The key of the open line. Null if Loki does not have it, for example because its time to keep it is over. */
    public val openKey: String? = openIndex?.let { lines[it].key }

    /** The place of the open line, or else of the first line that is older. */
    public val middle: Int = openIndex ?: newer.lines.size

    /** The time from the oldest line to the newest one. Null without lines. */
    public val period: TimeRange?
        get() {
            val newest = lines.firstOrNull() ?: return null
            return TimeRange(start = lines.last().line.time, end = newest.line.time.plusMillis(1))
        }

    /** The open line can be on a later page, because each line of this one has the same time. */
    internal val isOpenLineBehind: Boolean
        get() = older.next != null && older.lines.all { it.time == place.time && !place.isAt(it) }

    internal fun pagingOf(direction: Direction): LogPaging = if (direction == Direction.FORWARD) newer else older

    internal fun with(
        direction: Direction,
        paging: LogPaging,
    ): SurroundingLines =
        SurroundingLines(
            place = place,
            selector = selector,
            newer = if (direction == Direction.FORWARD) paging else newer,
            older = if (direction == Direction.FORWARD) older else paging,
            isUntilNow = isUntilNow,
        )
}
