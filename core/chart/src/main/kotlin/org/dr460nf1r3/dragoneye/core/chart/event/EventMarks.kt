package org.dr460nf1r3.dragoneye.core.chart.event

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent.AlertState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent.Annotation
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.alertLook

private val WORST_FIRST = listOf(Severity.CRITICAL, Severity.WARNING, Severity.INFO, Severity.NEUTRAL, Severity.OK)

/** What a chart draws for its events. All alerts together are one row without an overlap. */
@Immutable
internal data class EventMarks(
    val annotations: List<AnnotationMark> = emptyList(),
    val alerts: List<AlertMark> = emptyList(),
) {
    val rows: Int = listOf(annotations, alerts).count { it.isNotEmpty() }
}

/** An alert without an end is active until the end of the [window]. */
internal fun ChartEvent.times(window: LongRange): LongRange {
    val first = start.toEpochMilli()
    val open = if (this is AlertState) maxOf(a = window.last, b = first) else first
    return first..(end?.toEpochMilli() ?: open)
}

internal fun List<ChartEvent>.within(window: LongRange): List<ChartEvent> =
    filter { event -> event.times(window).let { it.first <= window.last && it.last >= window.first } }

@Composable
internal fun rememberMarks(
    events: StableList<ChartEvent>,
    window: LongRange,
): EventMarks = remember(events, window) { eventMarks(events, window) }

internal fun eventMarks(
    events: List<ChartEvent>,
    window: LongRange,
): EventMarks {
    val visible = events.within(window)
    return EventMarks(
        annotations =
            visible.filterIsInstance<Annotation>().map { annotation ->
                AnnotationMark(
                    start = annotation.start.toEpochMilli(),
                    end = annotation.end?.toEpochMilli(),
                    color = annotation.chartColor,
                )
            },
        alerts = visible.filterIsInstance<AlertState>().map { it.toMark(window) }.withoutOverlap(),
    )
}

private fun AlertState.toMark(window: LongRange): AlertMark {
    val times = times(window)
    return AlertMark(start = times.first, end = times.last, isFiring = isFiring, severity = alertLook(severity))
}

// A firing alert wins over a pending one, and then the worst severity wins.
private fun List<AlertMark>.withoutOverlap(): List<AlertMark> {
    val order = compareBy<AlertMark> { !it.isFiring }.thenBy { WORST_FIRST.indexOf(it.severity) }
    val parts =
        (map { it.start } + map { it.end }).toSortedSet().zipWithNext { start, end ->
            filter { it.start <= start && it.end >= end }.minWithOrNull(order)?.copy(start = start, end = end)
        }
    val short = filter { it.start == it.end }.filter { point -> none { it.start < it.end && point.start in it.times } }
    return (parts.filterNotNull() + short.distinctBy { it.start })
        .sortedBy { it.start }
        .fold(emptyList()) { joined, part ->
            val last = joined.lastOrNull()
            if (last != null && last.end == part.start && last.isAs(part)) {
                joined.dropLast(1) + last.copy(end = part.end)
            } else {
                joined + part
            }
        }
}

private val AlertMark.times: LongRange get() = start..end

private fun AlertMark.isAs(other: AlertMark) = isFiring == other.isFiring && severity == other.severity
