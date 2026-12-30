package org.dr460nf1r3.dragoneye.core.logs.run

import org.dr460nf1r3.dragoneye.core.logs.DroppedLines
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogPaging
import org.dr460nf1r3.dragoneye.core.logs.LogTail

// The memory of a line without its text.
private const val LINE_SIZE = 200

/** What came since the last change of the list. One change has all of it, because each one sorts the whole list. */
internal class News(
    private val lines: List<LogLine> = emptyList(),
    private val dropped: List<DroppedLines> = emptyList(),
    private val gaps: List<LogPaging> = emptyList(),
) {
    val isEmpty: Boolean = lines.isEmpty() && dropped.isEmpty() && gaps.isEmpty()
    val size: Int = lines.sumOf { LINE_SIZE + it.text.length }

    operator fun plus(tail: LogTail.Lines): News =
        News(lines = lines + tail.lines, dropped = dropped + listOfNotNull(tail.dropped), gaps = gaps)

    operator fun plus(gap: LogPaging): News = News(lines = lines, dropped = dropped, gaps = gaps + gap)

    fun addTo(list: LogPaging): LogPaging = gaps.fold(list, LogPaging::withNewer).withNewer(lines, dropped)
}
