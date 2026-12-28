package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.math.AXIS_NUMBERS
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLimits
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.chart.math.NumberPlaces
import org.dr460nf1r3.dragoneye.core.chart.math.linearAxis
import org.dr460nf1r3.dragoneye.core.chart.math.logAxis
import org.dr460nf1r3.dragoneye.core.chart.math.rangeOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import kotlin.math.abs

private const val SINGLE_VALUE_MARGIN = 0.1

// The ends of the axis do not depend on its length.
private val ANY_LENGTH = AxisLength(length = 1.0, minimumDistance = 1.0)

internal val FieldOptions.axis: Axis get() = graph?.axis ?: Axis()

/** A horizontal axis with some space on both sides of the [numbers], so a large point at the end is not cut. */
internal fun FieldOptions.paddedAxis(numbers: List<Double>): NumberPlaces =
    if (axis.scale is Scale.Logarithmic) {
        tightAxis(numbers)
    } else {
        NumberPlaces(linearAxis(values = numbers.asSequence(), limits = limits(), size = ANY_LENGTH).scale.bounds)
    }

/** A horizontal axis that ends at the lowest and the highest of the [numbers], or at the limits of the dashboard. */
internal fun FieldOptions.tightAxis(numbers: List<Double>): NumberPlaces {
    val finite = numbers.filter(Double::isFinite)
    val scale = axis.scale
    return if (scale is Scale.Logarithmic) {
        val axis = logAxis(values = finite.asSequence(), limits = limits(), size = ANY_LENGTH, base = scale.base)
        NumberPlaces(axis.scale.bounds, scale.base)
    } else {
        NumberPlaces(limits().tightBounds(finite))
    }
}

internal fun FieldOptions.limits(): AxisLimits =
    AxisLimits(
        min = min,
        max = max,
        softMin = axis.softMin,
        softMax = axis.softMax,
        isCentered = axis.hasCenteredZero == true,
    )

private fun AxisLimits.tightBounds(numbers: List<Double>): Bounds {
    val range = rangeOf(numbers) ?: 0.0..1.0
    val low = (min ?: listOfNotNull(range.start, softMin).min()).coerceIn(AXIS_NUMBERS)
    val high = (max ?: listOfNotNull(range.endInclusive, softMax).max()).coerceIn(AXIS_NUMBERS)
    val margin = (abs(low) * SINGLE_VALUE_MARGIN).takeIf { low - it < low } ?: 1.0
    return if (low < high) Bounds(min = low, max = high) else Bounds(min = low - margin, max = low + margin)
}
