package org.dr460nf1r3.dragoneye.core.chart.math

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

private const val DECIMAL = 10.0
private const val PADDING = 0.1
private const val DEFAULT_SIZE = 1e3
private const val SMALLEST_DELTA = 1e-24
private const val MAX_MAGNITUDES = 10
private const val DEFAULT_MAX = 100.0

/**
 * The range of an axis around the values from [low] to [high]. It has room on both sides, but it does not go over zero
 * or a soft limit only because of that. Ported from _rangeNum in src/uPlot.js of uPlot 1.6.32 (MIT).
 */
internal fun paddedRange(
    low: Double,
    high: Double,
    limits: AxisLimits,
): ClosedFloatingPointRange<Double> {
    val size = maxOf(a = abs(low), b = abs(high))
    val exactDelta = high - low
    val isFlat = exactDelta < SMALLEST_DELTA || abs(log10(size) - log10(exactDelta)) > MAX_MAGNITUDES
    val delta = if (isFlat) (if (low == 0.0 || high == 0.0) SMALLEST_DELTA else 0.0) else exactDelta
    val padding = listOf(delta, size, DEFAULT_SIZE).first { it != 0.0 }
    val step = DECIMAL.pow(floor(log10(padding))) / DECIMAL
    val share = if (delta == 0.0) 1.0 else PADDING
    val min =
        withSoftLimit(value = low, padded = roundDown(low - padding * share, step), limits.softMin)
            .coerceAtLeast(limits.min ?: Double.NEGATIVE_INFINITY)
    val max =
        -withSoftLimit(value = -high, padded = -roundUp(high + padding * share, step), limits.softMax?.unaryMinus())
            .coerceAtLeast(limits.max?.unaryMinus() ?: Double.NEGATIVE_INFINITY)
    return min..if (min == 0.0 && max == 0.0) DEFAULT_MAX else max + 0.0
}

// Zero is a soft limit that only counts if the padding reaches it. The upper end uses this with negative values.
private fun withSoftLimit(
    value: Double,
    padded: Double,
    soft: Double?,
): Double {
    val isReached = if (soft == null) value >= 0 && padded <= 0 else value >= soft
    return if (isReached) soft ?: 0.0 else padded
}
