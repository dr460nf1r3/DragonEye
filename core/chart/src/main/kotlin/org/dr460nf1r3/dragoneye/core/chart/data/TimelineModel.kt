package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.math.StateSpan

/** What a state timeline draws in the [window]. */
internal data class TimelineModel(
    val window: LongRange,
    val rows: List<TimelineRow>,
    /** How long a sample lasts. Null if a state lasts until the next one. */
    val step: Long? = null,
)

/** The space for half of a sample on both sides of the window. */
internal val TimelineModel.margin: Long get() = (step ?: 0) / 2

/** The time that the user chose. The window of the model has the [margin] too. */
internal val TimelineModel.shownWindow: LongRange get() = margin.let { window.first + it..window.last - it }

/** Where the blocks are, because the one of a sample has its middle at the sample. */
internal val TimelineModel.blockWindow: LongRange
    get() = margin.let { window.first + it..window.last + it }

/** The panel shows the time from the first to the last sample if it has no [window]. */
internal fun timelineModel(
    fields: List<PanelField>,
    window: LongRange?,
    isMergingEqualValues: Boolean,
    region: Region,
): TimelineModel {
    val times = fields.distinctBy { System.identityHashCode(it.frame) }.flatMap { it.frame.times().orEmpty() }
    val period = windowOf(window, times.filterNotNull())
    return TimelineModel(
        rows =
            timelineRows(
                fields = fields,
                window = period,
                isMergingEqualValues = isMergingEqualValues,
                region = region,
            ),
        window = period,
    )
}

/** Each sample, or each start and each end of a state in the window. */
internal fun TimelineModel.cursorStops(): CursorStops {
    val hasSamples = step != null
    val times =
        rows.flatMap { row -> row.spans.flatMap { if (hasSamples) listOf(it.start) else listOf(it.start, it.end) } }
    return CursorStops(times = times.filter { it < window.last }, window = window, isSnapping = hasSamples)
}

internal fun TimelineRow.stateAt(time: Long): TimelineState? = spans.find { time in it.start..<it.end }?.value

/**
 * The states of the row in the [window] without two equal ones after each other. A time without data has an empty text,
 * but not the time before the first sample, because that is only the step of the query.
 */
internal fun TimelineRow.courseIn(window: LongRange): List<StateSpan<String>> {
    val course = mutableListOf<StateSpan<String>>()
    spans.filter { it.end > window.first && it.start < window.last }.forEach { span ->
        val reached = course.lastOrNull()?.end ?: span.start
        if (reached < span.start) course += StateSpan(start = reached, end = span.start, value = "")
        val previous = course.lastOrNull()
        if (previous?.value == span.value.text) {
            course[course.lastIndex] = previous.copy(end = span.end)
        } else {
            course += StateSpan(start = span.start, end = span.end, value = span.value.text)
        }
    }
    val end = course.lastOrNull()?.end
    if (end != null && end < window.last) course += StateSpan(start = end, end = window.last, value = "")
    return course
}
