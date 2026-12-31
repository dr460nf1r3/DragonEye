package org.dr460nf1r3.dragoneye.core.chart.event

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import org.dr460nf1r3.dragoneye.core.chart.panel.CALCULATION_THREADS
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberCalculated
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent.AlertState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent.Annotation
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.look.alertLook
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import java.util.PriorityQueue

private val WORST_FIRST = listOf(Severity.CRITICAL, Severity.WARNING, Severity.INFO, Severity.NEUTRAL, Severity.OK)

private val NO_MARKS = EventMarks()

/** What a chart draws for its events. All alerts together are one row without an overlap. */
@Immutable
internal data class EventMarks(
    val annotations: List<AnnotationMark> = emptyList(),
    val alerts: List<AlertMark> = emptyList(),
)

/**
 * The marks in the [window], or null if the chart cannot have events. A movement of the time only selects from the
 * marks, because it runs for each frame.
 */
@Composable
internal fun rememberMarks(
    events: StableList<ChartEvent>?,
    window: LongRange,
    threads: CalculationThreads = CALCULATION_THREADS,
): EventMarks? {
    if (events == null) return null
    val marks = rememberCalculated(events, threads = threads) { eventMarks(events) } ?: NO_MARKS
    return remember(marks, window) { marks.within(window) }
}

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
        alerts = alerts.filter { it.start <= window.last && it.end >= window.first },
    )

private fun AlertState.toMark() =
    AlertMark(
        start = start.toEpochMilli(),
        end = end.toEpochMilli(),
        isFiring = isFiring,
        severity = alertLook(severity),
    )

// A firing alert wins over a pending one, and then the worst severity wins.
internal val WORST = compareBy<AlertMark> { !it.isFiring }.thenBy { WORST_FIRST.indexOf(it.severity) }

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

// A bar that is not as bad would hide a point, so it is cut there. Another point disappears.
private fun List<AlertMark>.cutBy(points: List<AlertMark>): List<AlertMark> {
    val next = ArrayDeque(points.sortedWith(compareBy<AlertMark> { it.start }.then(WORST)).distinctBy { it.start })
    val parts =
        flatMap { bar ->
            val before = next.takeFirst { it.start < bar.start }
            val inside = next.takeFirst { it.start <= bar.end }
            before + bar.cutAt(inside.filter { WORST.compare(it, bar) < 0 })
        }
    return parts + next
}

private fun AlertMark.cutAt(points: List<AlertMark>): List<AlertMark> {
    val edges = listOf(start) + points.map { it.start } + end
    val parts = edges.zipWithNext { from, to -> copy(start = from, end = to) }
    return parts.zip(points + null).flatMap { (part, point) ->
        listOfNotNull(part.takeIf { it.start < it.end }, point)
    }
}

private fun ArrayDeque<AlertMark>.takeFirst(isNext: (AlertMark) -> Boolean): List<AlertMark> =
    takeWhile(isNext).also { taken -> repeat(taken.size) { removeFirst() } }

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
