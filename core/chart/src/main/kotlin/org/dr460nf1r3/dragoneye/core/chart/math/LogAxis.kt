package org.dr460nf1r3.dragoneye.core.chart.math

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow

private const val DEFAULT_MAX = 100.0
private const val DECIMAL_BASE = 10
private const val BINARY_BASE = 2

// A power of ten with a larger exponent is infinite or zero, and the axis would have a tick for each number between.
private const val LARGEST_EXPONENT = 300.0

// The digits between two powers that get a tick, from much to little space.
private val DIGITS = listOf((1..9).toList(), listOf(1, 2, 3, 5, 7), listOf(1, 2, 5))
private val LAST_DIGITS = listOf(9, 7, 5)

/**
 * An axis whose ends are powers of the [base], which is 2 or 10. Values that are not positive have no place on it.
 * Ported from packages/grafana-ui/src/components/uPlot/config/UPlotScaleBuilder.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun logAxis(
    values: Sequence<Double>,
    limits: AxisLimits,
    size: AxisLength,
    base: Int,
): ValueAxis {
    val radix = radixOf(base)
    val positive = values.filter { it > 0 && it.isFinite() }.toList()
    val low = limits.min?.takeIf { it > 0 } ?: positive.minOrNull()
    val high = limits.max?.takeIf { it > 0 } ?: positive.maxOrNull()
    val bounds =
        if (low == null || high == null) {
            Bounds(min = 1.0, max = DEFAULT_MAX)
        } else {
            powerRange(
                low = low,
                high = high,
                base = radix,
                smallest = if (limits.isWhole) 0.0 else Double.NEGATIVE_INFINITY,
            )
        }
    return ValueAxis(LogScale(bounds), logTicks(bounds, size, radix))
}

private fun powerRange(
    low: Double,
    high: Double,
    base: Double,
    smallest: Double,
): Bounds {
    val isFlat = low == high
    val first = floor(limitedExponent(if (isFlat) low / base else low, base)).coerceAtLeast(smallest)
    val last = ceil(limitedExponent(if (isFlat) high * base else high, base))
    return Bounds(min = powerOf(base, first), max = powerOf(base, if (last > first) last else first + 1))
}

// Ported from logAxisSplits, log10AxisValsFilt and log2AxisValsFilt in src/uPlot.js of uPlot 1.6.32 (MIT).
internal fun logTicks(
    bounds: Bounds,
    size: AxisLength,
    base: Double,
): List<Double> {
    val exponents = Math.round(exponent(bounds.min, base))..Math.round(exponent(bounds.max, base))
    val powerLength = size.length / (exponents.last - exponents.first)
    val stride = ceil(size.minimumDistance / powerLength).toLong().coerceAtLeast(1)
    val detail = LAST_DIGITS.indexOfFirst { powerLength * (1 - log10(it.toDouble())) >= size.minimumDistance }
    val digits = if (base == DECIMAL_BASE.toDouble()) DIGITS.getOrElse(detail) { listOf(1) } else listOf(1)
    return exponents
        .asSequence()
        .filter { (exponents.last - it) % stride == 0L }
        .flatMap { exponent -> digits.map { clean(it * powerOf(base, exponent.toDouble())) } }
        .filter { it in bounds.min..bounds.max }
        .toList()
}

internal fun radixOf(base: Int): Double = (if (base == BINARY_BASE) base else DECIMAL_BASE).toDouble()

internal fun exponent(
    value: Double,
    base: Double,
): Double = if (base == BINARY_BASE.toDouble()) log2(value) else log10(value)

/** The exponent of a [value] above zero, so far from the ends of the numbers that its power is one too. */
internal fun limitedExponent(
    value: Double,
    base: Double,
): Double {
    val largest = floor(LARGEST_EXPONENT / log10(base))
    return clean(exponent(value, base).coerceIn(minimumValue = -largest, maximumValue = largest))
}

internal fun powerOf(
    base: Double,
    exponent: Double,
): Double = clean(base.pow(exponent))
