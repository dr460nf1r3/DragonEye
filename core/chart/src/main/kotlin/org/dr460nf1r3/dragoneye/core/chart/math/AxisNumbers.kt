package org.dr460nf1r3.dragoneye.core.chart.math

// Leaves room for the padding on each side of an axis, and for the difference between its ends.
private const val LARGEST_VALUE = Double.MAX_VALUE / 16

/** The numbers that an axis can have. A drawing would otherwise calculate with a length that is not finite. */
internal val AXIS_NUMBERS: ClosedFloatingPointRange<Double> = -LARGEST_VALUE..LARGEST_VALUE

/** The limits of a dashboard can be any number. */
internal fun AxisLimits.inAxisNumbers(): AxisLimits =
    copy(
        min = min?.coerceIn(AXIS_NUMBERS),
        max = max?.coerceIn(AXIS_NUMBERS),
        softMin = softMin?.coerceIn(AXIS_NUMBERS),
        softMax = softMax?.coerceIn(AXIS_NUMBERS),
    )
