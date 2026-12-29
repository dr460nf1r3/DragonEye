package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToLong

private const val BINARY = 2
private const val MOST_STEPS = 1e15

/**
 * The buckets from the one of [lowest] to the one of [highest]. With a [base], the size is a step of the exponent.
 * Ported from public/app/features/transformers/calculateHeatmap/heatmap.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class BucketAxis(
    lowest: Double,
    highest: Double,
    size: Double,
    private val base: Int? = null,
) {
    // Two limits with a smaller distance would be the same number.
    private val size = size.coerceAtLeast(listOf(lowest, highest).maxOf { abs(exponentOf(it)) } / MOST_STEPS)
    private val first = startOf(lowest)

    /** Not more than an `Int` holds, so a product of two of them is correct. */
    val count: Long = stepsTo(highest).coerceIn(0L..<Int.MAX_VALUE) + 1

    /** Null for a value outside the axis. */
    fun placeOf(value: Double): Int? = stepsTo(value).takeIf { it in 0..<count }?.toInt()

    /** The lower limit of the bucket. */
    fun limitAt(place: Int): Double {
        val limit = first + place * size
        return if (base == null) limit else base.toDouble().pow(limit)
    }

    private fun stepsTo(value: Double): Long = ((startOf(value) - first) / size).roundToLong()

    private fun startOf(value: Double): Double = floor(exponentOf(value) / size) * size

    // The logarithm of a power of the base can be a little too small, and its value would be in the wrong bucket.
    private fun exponentOf(value: Double): Double {
        if (base == null) return value
        val exponent = if (base == BINARY) log2(value) else log10(value)
        val nearest = exponent.roundToLong().toDouble()
        return if (base.toDouble().pow(nearest) == value) nearest else exponent
    }
}
