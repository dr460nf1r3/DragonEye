package org.dr460nf1r3.dragoneye.core.chart.math

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

// A double has 15 exact digits, and the last one can be wrong after a calculation.
private val EXACT_DIGITS = MathContext(14)
private const val LARGEST_WHOLE = 1e14

/** Removes the error of a calculation, for example of 0.30000000000000004. */
internal fun clean(value: Double): Double =
    if (abs(value) <= LARGEST_WHOLE || value % 1 != 0.0) rounded(value) else value

// Zero can have a sign, which would be visible in a label.
private fun rounded(value: Double): Double =
    if (value.isFinite()) BigDecimal(value).round(EXACT_DIGITS).toDouble() + 0.0 else value

internal fun roundDown(
    value: Double,
    step: Double,
): Double = clean(floor(clean(value / step)) * step)

internal fun roundUp(
    value: Double,
    step: Double,
): Double = clean(ceil(clean(value / step)) * step)
