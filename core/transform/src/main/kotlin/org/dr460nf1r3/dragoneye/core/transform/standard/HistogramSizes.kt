package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow

private const val HALF = 0.5
private const val SMALLEST_POWER = -9
private const val LARGEST_POWER = 9
private const val NEXT_POWER = 10.0
private val STEPS = listOf("1", "2", "2.5", "4", "5")

/**
 * The sizes that a bucket can have if the values decide it.
 * Ported from packages/grafana-data/src/transformations/transformers/histogram.ts of Grafana 13.4.0 (Apache-2.0).
 */
public val HISTOGRAM_BUCKET_SIZES: List<Double> =
    (SMALLEST_POWER..LARGEST_POWER)
        .flatMap { power -> STEPS.map { "${it}e$power".toDouble() } }
        .filter { it != 2.5 }

/** Ported from packages/grafana-data/src/transformations/transformers/histogram.ts of Grafana 13.4.0 (Apache-2.0). */
public fun roundedDownTo(
    value: Double,
    increment: Double,
): Double = floor(value / increment) * increment

/** Ported from packages/grafana-data/src/transformations/transformers/histogram.ts of Grafana 13.4.0 (Apache-2.0). */
public fun roundedUpTo(
    value: Double,
    increment: Double,
): Double = ceil(value / increment) * increment

/**
 * The size for about [count] buckets, which is never smaller than the smallest distance between two of the [values].
 * Ported from packages/grafana-data/src/transformations/transformers/histogram.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun bucketSizeFor(
    values: List<List<Double>>,
    count: Int,
): Double {
    val sorted = sortedNumbers(values)
    val smallest = sorted.smallestDistance() ?: 1.0
    val target = if (sorted.isEmpty()) 0.0 else (sorted.last() - sorted.first()) / count
    val larger =
        generateSequence(HISTOGRAM_BUCKET_SIZES.takeLast(STEPS.size)) { sizes -> sizes.map { it * NEXT_POWER } }
    val sizes = (HISTOGRAM_BUCKET_SIZES.asSequence() + larger.flatten()).takeWhile(Double::isFinite)
    return sizes.firstOrNull { target < it && it >= smallest } ?: Double.MAX_VALUE
}

// The largest result has millions of values, and as objects they would need too much memory on a phone.
private fun sortedNumbers(values: List<List<Double>>): DoubleArray {
    val sorted = DoubleArray(values.sumOf { it.size })
    values.asSequence().flatten().forEachIndexed { index, value -> sorted[index] = value }
    sorted.sort()
    return sorted
}

private fun DoubleArray.smallestDistance(): Double? =
    (1..lastIndex)
        .asSequence()
        .map { this[it] - this[it - 1] }
        .filter { it != 0.0 }
        .minOrNull()

internal fun roundedTo(
    value: Double,
    places: Int,
): Double {
    if (value == floor(value)) return value
    val power = 10.0.pow(places)
    return floor(value * power * (1 + Math.ulp(1.0)) + HALF) / power
}
