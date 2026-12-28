package org.dr460nf1r3.dragoneye.surface.widget

import org.dr460nf1r3.dragoneye.core.surface.AlertCounts
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText

/** One line next to the number of alerts. The [severity] is null if the line is about more than one. */
internal data class SideLine(
    val text: String,
    val count: Int,
    val severity: Severity?,
)

/** A line for each severity, the worst one first. The word [firing] is the only one if no alert fires. */
internal fun SurfaceText.sideOf(
    counts: AlertCounts,
    firing: String,
): List<SideLine> =
    counts.bySeverity.entries
        .map { (severity, count) -> SideLine(count(severity, count), count = count, severity = severity.look()) }
        .ifEmpty { listOf(SideLine(firing, count = 0, severity = null)) }

/** The worst severity stays if there is only one line. Otherwise, the last line has the number of the other alerts. */
internal fun List<SideLine>.fitInto(
    lines: Int,
    text: SurfaceText,
): List<SideLine> {
    if (size <= lines) return this
    val shown = take((lines - 1).coerceAtLeast(1))
    val hidden = drop(shown.size).sumOf { it.count }
    return if (lines == 1) shown else shown + SideLine(text.more(hidden), count = hidden, severity = null)
}
