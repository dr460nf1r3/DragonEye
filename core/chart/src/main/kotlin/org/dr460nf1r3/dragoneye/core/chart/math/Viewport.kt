package org.dr460nf1r3.dragoneye.core.chart.math

import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Duration
import java.time.Instant

/** Prometheus has no useful data below some seconds. */
internal val MIN_VIEWPORT: Duration = Duration.ofSeconds(10)

internal val MAX_VIEWPORT: Duration = Duration.ofDays(3660)

private val LENGTHS = MIN_VIEWPORT.toMillis().toDouble()..MAX_VIEWPORT.toMillis().toDouble()

/** Shows a period that is [factor] times shorter. The time at the [focus] stays where it is, from 0 to 1. */
internal fun zoom(
    range: TimeRange,
    factor: Double,
    focus: Double,
): TimeRange {
    if (!factor.isFinite() || factor <= 0) return range
    val length = (range.milliseconds() / factor).coerceIn(LENGTHS)
    val fixed = range.start.toEpochMilli() + range.milliseconds() * focus
    return rangeOf(start = (fixed - length * focus).toLong(), length = length.toLong())
}

/** Moves the period by a [fraction] of its length. A positive one goes to later times. */
internal fun pan(
    range: TimeRange,
    fraction: Double,
): TimeRange =
    rangeOf(
        start = range.start.toEpochMilli() + (range.milliseconds() * fraction).toLong(),
        length = range.milliseconds(),
    )

internal fun TimeRange.toWindow(): LongRange = start.toEpochMilli()..end.toEpochMilli()

private fun TimeRange.milliseconds(): Long = Duration.between(start, end).toMillis()

private fun rangeOf(
    start: Long,
    length: Long,
): TimeRange = TimeRange(start = Instant.ofEpochMilli(start), end = Instant.ofEpochMilli(start + length))
