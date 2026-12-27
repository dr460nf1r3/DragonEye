package org.dr460nf1r3.dragoneye.core.chart.math

import kotlin.math.asinh

/** Almost linear between minus and plus [linearThreshold], and logarithmic outside of it. */
internal class SymmetricLogScale(
    override val bounds: Bounds,
    val linearThreshold: Double,
) : ValueScale {
    override fun fraction(value: Double): Double =
        (placeOf(value) - placeOf(bounds.min)) / (placeOf(bounds.max) - placeOf(bounds.min))

    private fun placeOf(value: Double) = asinh(value / linearThreshold)
}
