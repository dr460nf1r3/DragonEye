package org.dr460nf1r3.dragoneye.core.chart.math

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.round

// Leaves room for the padding on each side of the axis.
private const val LARGEST_VALUE = Double.MAX_VALUE / 16
private val VALUES = -LARGEST_VALUE..LARGEST_VALUE
private const val DECIMAL = 10.0
private const val DEFAULT_MAX = 100.0
private const val MAX_TICKS = 1000

// The labels have at most six decimals, so they cannot show a smaller difference.
private const val SMALLEST_DIFFERENCE = 5e-7
private val DECIMAL_STEPS = listOf(1.0, 2.0, 2.5, 5.0, 10.0)

/**
 * An axis for the values, which can be empty.
 * Ported from packages/grafana-ui/src/components/uPlot/config/UPlotScaleBuilder.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun linearAxis(
    values: Sequence<Double>,
    limits: AxisLimits,
    size: AxisLength,
    steps: TickSteps = TickSteps.DECIMAL,
): ValueAxis {
    val bounds = boundsOf(values.filter(Double::isFinite).map { it.coerceIn(VALUES) }.toList(), limits)
    return ValueAxis(LinearScale(bounds), linearTicks(bounds = bounds, limits = limits, size = size, steps = steps))
}

private fun boundsOf(
    values: List<Double>,
    limits: AxisLimits,
): Bounds {
    val fixedMin = limits.min?.takeIf { limits.softMin == null }
    val fixedMax = limits.max?.takeIf { limits.softMax == null }
    val range = limits.rangeOf(values)
    val low = fixedMin ?: range?.start ?: 0.0
    val high = fixedMax ?: range?.endInclusive ?: maxOf(a = low, b = DEFAULT_MAX)
    val padded = paddedRange(low, high, limits).withoutNoise().let { if (limits.isWhole) it.toWhole() else it }
    return usableBounds(min = fixedMin ?: padded.start, max = fixedMax ?: padded.endInclusive)
}

// Noise around a value is a flat line. Values around zero stay, because their labels can have a smaller unit.
private fun ClosedFloatingPointRange<Double>.withoutNoise(): ClosedFloatingPointRange<Double> {
    val size = maxOf(a = abs(start), b = abs(endInclusive))
    val isNoise = endInclusive - start < SMALLEST_DIFFERENCE * minOf(a = size, b = 1.0)
    val flat = round(endInclusive / SMALLEST_DIFFERENCE) * SMALLEST_DIFFERENCE
    return if (isNoise) clean(flat)..clean(flat) else this
}

private fun ClosedFloatingPointRange<Double>.toWhole() = floor(start)..ceil(endInclusive)

private fun usableBounds(
    min: Double,
    max: Double,
): Bounds =
    when {
        min < max -> Bounds(min = min, max = max)
        min == max && min < 0 -> Bounds(min = min * 2, max = 0.0)
        min == max && min > 0 -> Bounds(min = 0.0, max = max * 2)
        else -> Bounds(min = 0.0, max = DEFAULT_MAX)
    }

// Ported from findIncr and numAxisSplits in src/uPlot.js of uPlot 1.6.32 (MIT).
private fun linearTicks(
    bounds: Bounds,
    limits: AxisLimits,
    size: AxisLength,
    steps: TickSteps,
): List<Double> {
    val smallest = (bounds.max - bounds.min) * size.minimumDistance / size.length
    val step = if (steps == TickSteps.BINARY) binaryStep(smallest) else decimalStep(smallest)
    val first = ceil(clean(bounds.min / step))
    val ticks =
        generateSequence(first) { it + 1 }
            .map { clean(it * step) }
            .takeWhile { it <= bounds.max }
            .take(MAX_TICKS)
            .filter { it >= bounds.min && (!limits.isWhole || it % 1 == 0.0) }
            .distinct()
            .toList()
    return ticks.ifEmpty { listOf(bounds.min, bounds.max) }
}

// Data has whole powers of two, but a part of a byte does not exist.
private fun binaryStep(smallest: Double): Double = 2.0.pow(ceil(log2(smallest)).coerceAtLeast(0.0))

private fun decimalStep(smallest: Double): Double {
    val power = DECIMAL.pow(floor(log10(smallest)))
    return DECIMAL_STEPS.map { clean(it * power) }.firstOrNull { it >= clean(smallest) && it > 0 } ?: smallest
}
