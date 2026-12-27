package org.dr460nf1r3.dragoneye.core.chart.math

import kotlin.math.abs

/** What the dashboard says about an axis. The data can go over a soft limit, but not over a hard one. */
internal data class AxisLimits(
    val min: Double? = null,
    val max: Double? = null,
    val softMin: Double? = null,
    val softMax: Double? = null,
    /** True if zero is in the middle of the axis. */
    val isCentered: Boolean = false,
    /** True if the values have no decimals, so a tick between two whole numbers would be wrong. */
    val isWhole: Boolean = false,
)

/** The lowest and the highest of the [values], which must be finite, or null without one. */
internal fun AxisLimits.rangeOf(values: List<Double>): ClosedFloatingPointRange<Double>? {
    val largest = values.maxOfOrNull(::abs)
    return when {
        largest == null -> null
        isCentered -> (if (largest == 0.0) CENTERED_ZERO else largest).let { -it..it }
        else -> values.min()..values.max()
    }
}

// The size of an axis around values that are all zero.
private const val CENTERED_ZERO = 80.0
