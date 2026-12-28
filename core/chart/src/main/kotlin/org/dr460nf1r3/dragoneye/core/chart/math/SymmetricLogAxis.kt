package org.dr460nf1r3.dragoneye.core.chart.math

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sign

private const val DEFAULT_MAX = 100.0

/**
 * An axis whose ends are powers of the [base] on both sides of zero.
 * Ported from packages/grafana-ui/src/components/uPlot/config/UPlotScaleBuilder.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun symmetricLogAxis(
    values: Sequence<Double>,
    limits: AxisLimits,
    size: AxisLength,
    base: Int,
    linearThreshold: Double,
): ValueAxis {
    val radix = radixOf(base)
    val threshold = if (linearThreshold > 0 && linearThreshold.isFinite()) linearThreshold else 1.0
    val ends = limits.inAxisNumbers()
    val range = limits.rangeOf(values.filter(Double::isFinite).toList())
    val natural = if (range == null) 0.0..DEFAULT_MAX else powerRange(range, radix, limits.isWhole)
    val min = ends.min?.takeIf { limits.softMin == null } ?: natural.start
    val max = ends.max?.takeIf { limits.softMax == null } ?: natural.endInclusive
    val bounds = if (min < max) Bounds(min = min, max = max) else Bounds(min = 0.0, max = DEFAULT_MAX)
    val scale = SymmetricLogScale(bounds, threshold)
    return ValueAxis(scale, if (scale.isLinear()) linearTicks(bounds, size) else powerTicks(scale, size, radix))
}

private fun SymmetricLogScale.isLinear() = bounds.min >= -linearThreshold && bounds.max <= linearThreshold

private fun linearTicks(
    bounds: Bounds,
    size: AxisLength,
): List<Double> =
    linearAxis(values = emptySequence(), limits = AxisLimits(min = bounds.min, max = bounds.max), size = size).ticks

// Ported from rangeAsinh, rangeLog and logBound in src/utils.js of uPlot 1.6.32 (MIT).
private fun powerRange(
    range: ClosedFloatingPointRange<Double>,
    base: Double,
    isWhole: Boolean,
): ClosedFloatingPointRange<Double> {
    val (low, high) = range.run { start to endInclusive }
    val min = powerAt(value = low, base = base, isUpper = false)
    val max = powerAt(value = high, base = base, isUpper = true)
    val ends =
        when {
            low == 0.0 && high == 0.0 -> {
                -1.0..1.0
            }

            low != high && min != max -> {
                min..max
            }

            else -> {
                val below = powerAt(value = if (low < 0) low * base else low / base, base = base, isUpper = false)
                val above = powerAt(value = if (high < 0) high / base else high * base, base = base, isUpper = true)
                below..above
            }
        }
    return if (isWhole) floor(ends.start)..ceil(ends.endInclusive) else ends
}

private fun powerAt(
    value: Double,
    base: Double,
    isUpper: Boolean,
): Double =
    if (value == 0.0) {
        0.0
    } else {
        val exponent = limitedExponent(abs(value), base)
        val isAwayFromZero = if (value < 0) !isUpper else isUpper
        sign(value) * powerOf(base, if (isAwayFromZero) ceil(exponent) else floor(exponent))
    }

// The powers grow from zero in both directions, so both sides of a symmetric axis leave out the same ones.
private fun powerTicks(
    scale: SymmetricLogScale,
    size: AxisLength,
    base: Double,
): List<Double> {
    val largest = maxOf(a = abs(scale.bounds.min), b = abs(scale.bounds.max))
    val distance = size.minimumDistance / size.length
    val magnitudes = mutableListOf(0.0)
    generateSequence(ceil(limitedExponent(scale.linearThreshold, base))) { it + 1 }
        .map { powerOf(base, it) }
        .takeWhile { it <= largest && it.isFinite() }
        .filter { scale.fraction(it) - scale.fraction(magnitudes.last()) >= distance }
        .forEach { magnitudes += it }
    return (magnitudes.drop(1).asReversed().map { -it } + magnitudes)
        .filter { it in scale.bounds.min..scale.bounds.max }
        .ifEmpty { listOf(scale.bounds.min, scale.bounds.max) }
}
