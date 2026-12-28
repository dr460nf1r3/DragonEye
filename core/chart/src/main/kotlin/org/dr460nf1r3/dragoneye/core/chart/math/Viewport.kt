package org.dr460nf1r3.dragoneye.core.chart.math

import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Instant

/**
 * Shows a part of the axis that is [factor] times shorter. The place at the [focus] stays where it is, from 0 to 1.
 * A place on a horizontal axis is a whole number, which is the milliseconds on an axis of time.
 */
internal fun zoom(
    window: LongRange,
    factor: Double,
    focus: Double,
    reach: ViewReach,
): LongRange {
    if (!factor.isFinite() || factor <= 0) return window
    val length = (window.length() / factor).coerceIn(reach.lengths.first.toDouble()..reach.lengths.last.toDouble())
    val fixed = window.first + window.length() * focus
    return windowOf(start = (fixed - length * focus).toLong(), length = length.toLong(), bounds = reach.bounds)
}

/** Moves the window by a [fraction] of its length. A positive one goes to later times or higher numbers. */
internal fun pan(
    window: LongRange,
    fraction: Double,
    reach: ViewReach,
): LongRange =
    windowOf(
        start = window.first + (window.length() * fraction).toLong(),
        length = window.length(),
        bounds = reach.bounds,
    )

internal fun TimeRange.toWindow(): LongRange = start.toEpochMilli()..end.toEpochMilli()

internal fun LongRange.toTimeRange(): TimeRange =
    TimeRange(start = Instant.ofEpochMilli(first), end = Instant.ofEpochMilli(last))

private fun LongRange.length(): Long = last - first

private fun windowOf(
    start: Long,
    length: Long,
    bounds: LongRange?,
): LongRange {
    val first = if (bounds == null) start else minOf(a = start, b = bounds.last - length).coerceAtLeast(bounds.first)
    return first..first + length
}
