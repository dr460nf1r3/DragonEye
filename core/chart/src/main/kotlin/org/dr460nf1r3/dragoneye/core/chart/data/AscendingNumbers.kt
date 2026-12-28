package org.dr460nf1r3.dragoneye.core.chart.data

private const val SAMPLES = 50

/**
 * Whether the numbers rise, as far as the [samples] show it. A missing one does not count.
 * Ported from isLikelyAscendingVector in packages/grafana-data/src/transformations/transformers/joinDataFrames.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
internal fun List<Double?>.areAscending(samples: Int = SAMPLES): Boolean {
    val first = indexOfFirst { it != null }
    val last = indexOfLast { it != null }
    val stride = ((last - first + 1) / samples).coerceAtLeast(1)
    val present = if (first < 0) emptyList() else (first..last step stride).mapNotNull(::get)
    return present.zipWithNext().none { (number, next) -> next <= number }
}
