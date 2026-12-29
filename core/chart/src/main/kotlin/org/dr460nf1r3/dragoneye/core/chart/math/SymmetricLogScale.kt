package org.dr460nf1r3.dragoneye.core.chart.math

import kotlin.math.abs
import kotlin.math.asinh
import kotlin.math.ln
import kotlin.math.sign

/** Almost linear between minus and plus [linearThreshold], and logarithmic outside of it. */
internal class SymmetricLogScale(
    override val bounds: Bounds,
    val linearThreshold: Double,
) : ValueScale {
    override fun fraction(value: Double): Double =
        (placeOf(value) - placeOf(bounds.min)) / (placeOf(bounds.max) - placeOf(bounds.min))

    // Far from zero, both functions are equal, and the quotient can be infinite.
    private fun placeOf(value: Double): Double {
        val quotient = value / linearThreshold
        return if (quotient.isInfinite() && value.isFinite()) {
            sign(value) * (ln(abs(value)) - ln(linearThreshold) + ln(2.0))
        } else {
            asinh(quotient)
        }
    }
}
