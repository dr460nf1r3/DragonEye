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
import java.util.PriorityQueue

private val WORST_FIRST = listOf(Severity.CRITICAL, Severity.WARNING, Severity.INFO, Severity.NEUTRAL, Severity.OK)

private const val ACTIVE = Long.MAX_VALUE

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

// A movement of the time only selects from the marks, because it runs for each frame.
@Composable
internal fun rememberMarks(
    events: StableList<ChartEvent>,
    window: LongRange,
): EventMarks {
    val marks = remember(events) { eventMarks(events) }
    return remember(marks, window) { marks.within(window) }
}

/** The marks for each time. An alert without an end has [ACTIVE] as its end. */
internal fun eventMarks(events: List<ChartEvent>): EventMarks =
    EventMarks(
        annotations =
            events.filterIsInstance<Annotation>().map { annotation ->
                AnnotationMark(
                    start = annotation.start.toEpochMilli(),
                    end = annotation.end?.toEpochMilli(),
                    color = annotation.chartColor,
                )
            },
        alerts = events.filterIsInstance<AlertState>().map { it.toMark() }.withoutOverlap(),
    )

internal fun EventMarks.within(window: LongRange): EventMarks =
    EventMarks(
        annotations = annotations.filter { it.start <= window.last && it.last >= window.first },
        alerts =
            alerts
                .filter { it.start <= window.last && it.end >= window.first }
                .map { if (it.end == ACTIVE) it.copy(end = window.last) else it },
    )

private fun AlertState.toMark() =
    AlertMark(
        start = start.toEpochMilli(),
        end = end?.toEpochMilli() ?: ACTIVE,
        isFiring = isFiring,
        severity = alertLook(severity),
    )

// A firing alert wins over a pending one, and then the worst severity wins.
private val WORST = compareBy<AlertMark> { !it.isFiring }.thenBy { WORST_FIRST.indexOf(it.severity) }

private fun List<AlertMark>.withoutOverlap(): List<AlertMark> {
    val (points, bars) = partition { it.start == it.end }
    val next = ArrayDeque(bars.sortedBy { it.start })
    val active = PriorityQueue(WORST)
    val parts =
        bars.flatMap { listOf(it.start, it.end) }.toSortedSet().zipWithNext { start, end ->
            while (next.firstOrNull()?.start == start) active += next.removeFirst()
            while (active.peek()?.let { it.end <= start } == true) active.remove()
            active.peek()?.copy(start = start, end = end)
        }
    return joined(parts.filterNotNull().cutBy(points))
}

/** Puts a point in front of a bar that is not as bad, because the bar would hide it. Another point disappears. */
private fun List<AlertMark>.cutBy(points: List<AlertMark>): List<AlertMark> {
    val next = ArrayDeque(points.sortedWith(compareBy<AlertMark> { it.start }.then(WORST)).distinctBy { it.start })
    return buildList {
        this@cutBy.forEach { bar ->
            var rest = bar
            while (next.isNotEmpty() && next.first().start < bar.start) add(next.removeFirst())
            while (next.isNotEmpty() && next.first().start <= bar.end) {
                val point = next.removeFirst()
                if (WORST.compare(point, bar) < 0) {
                    if (rest.start < point.start) add(rest.copy(end = point.start))
                    add(point)
                    rest = rest.copy(start = point.start)
                }
            }
            if (rest.start < rest.end) add(rest)
        }
        addAll(next)
    }
}

private fun joined(parts: List<AlertMark>): List<AlertMark> =
    buildList {
        parts.forEach { part ->
            val last = lastOrNull()
            if (last != null && last.end == part.start && last.isAs(part)) {
                this[lastIndex] = last.copy(end = part.end)
            } else {
                add(part)
            }
        }
    }

private val AnnotationMark.last: Long get() = end ?: start

private fun AlertMark.isAs(other: AlertMark) = isFiring == other.isFiring && severity == other.severity
