package org.dr460nf1r3.dragoneye.core.chart.math

import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import kotlin.math.asinh
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sinh

/**
 * The lower and the upper limit for each of the rising [values]. A bucket ends where the next one starts, and the
 * outermost one has the size of its neighbour on this [scale].
 */
internal fun bucketLimits(
    values: List<Double>,
    side: BucketSide,
    scale: Scale,
): List<Pair<Double, Double>> {
    val places = values.map(scale::placeOf)
    val firstSize = if (places.size > 1) places[1] - places[0] else scale.singleSize()
    val lastSize = if (places.size > 1) places.last() - places[places.lastIndex - 1] else firstSize
    val edges =
        when (side) {
            BucketSide.BELOW -> {
                listOf(scale.valueAt(places.first() - firstSize)) + values
            }

            BucketSide.ABOVE -> {
                values + scale.valueAt(places.last() + lastSize)
            }

            BucketSide.AROUND -> {
                val middles = places.zipWithNext { place, next -> (place + next) / 2 }
                (listOf(places.first() - firstSize / 2) + middles + (places.last() + lastSize / 2)).map(scale::valueAt)
            }
        }
    return edges.map(::clean).zipWithNext()
}

private fun Scale.placeOf(value: Double): Double =
    when (this) {
        Scale.Linear -> value
        is Scale.Logarithmic -> ln(value)
        is Scale.SymmetricLogarithmic -> asinh(value / linearThreshold)
    }

private fun Scale.valueAt(place: Double): Double =
    when (this) {
        Scale.Linear -> place
        is Scale.Logarithmic -> exp(place)
        is Scale.SymmetricLogarithmic -> sinh(place) * linearThreshold
    }

private fun Scale.singleSize(): Double = if (this is Scale.Logarithmic) ln(radixOf(base)) else 1.0
