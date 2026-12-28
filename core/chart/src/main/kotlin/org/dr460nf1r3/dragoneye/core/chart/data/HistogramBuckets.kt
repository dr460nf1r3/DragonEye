package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLimits
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.chart.math.NumberPlaces
import org.dr460nf1r3.dragoneye.core.chart.math.clean
import org.dr460nf1r3.dragoneye.core.chart.math.logAxis
import org.dr460nf1r3.dragoneye.core.chart.math.roundDown
import org.dr460nf1r3.dragoneye.core.chart.math.roundUp
import kotlin.math.abs
import kotlin.math.roundToInt

private const val GROWTH_BASE = 2
private const val MOST_EDGES = 1e9

// Two buckets of the same size differ in the last digits.
private const val SAME_SIZE = 1e-4

/** The [buckets] of a histogram, from the lowest one, with their [spans] on the horizontal axis. */
internal class HistogramBuckets(
    val places: NumberPlaces,
    /** Null on an axis with round numbers, because its buckets have no round limits. */
    val edges: BucketEdges?,
    private val buckets: List<HistogramBucket>,
    spans: List<LongRange>,
    private val text: (Double) -> String,
) {
    val rows: List<Int> = buckets.map { it.row }
    val starts: List<Long> = spans.map { it.first }
    val ends: List<Long> = spans.map { it.last }
    val bounds: Bounds get() = places.bounds
    val base: Int? get() = places.base
    val window: LongRange get() = places.window

    /** Null for a place between two buckets. */
    fun indexAt(place: Long): Int? {
        val found = starts.binarySearch(place)
        val index = if (found < 0) -found - 2 else found
        return index.takeIf { it >= 0 && place <= ends[it] }
    }

    fun limitsAt(index: Int): Pair<String, String> = buckets[index].run { text(low) to text(high) }

    fun textAt(index: Int): String = limitsAt(index).run { "$first – $second" }
}

/**
 * The axis is linear for buckets of the same size and logarithmic for other ones. Where a logarithm is not possible,
 * all buckets have the same width. The [min] and the [max] of the dashboard are only for a linear axis. Null without a
 * bucket.
 * Ported from public/app/plugins/panel/histogram/Histogram.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun histogramBuckets(
    limits: HistogramLimits,
    min: Double? = null,
    max: Double? = null,
): HistogramBuckets? {
    val buckets =
        limits.pairs
            .asSequence()
            .mapIndexedNotNull(::bucketOf)
            .filter { it.low < it.high }
            .sortedBy { it.low }
            .toList()
    return when {
        buckets.isEmpty() -> null
        buckets.haveSameSize() -> linearBuckets(buckets = buckets, text = limits.text, min = min, max = max)
        buckets.all { it.low > 0 && it.high.isFinite() } -> growingBuckets(buckets, limits.text)
        else -> equalBuckets(buckets, limits.text)
    }
}

private fun bucketOf(
    row: Int,
    limits: Pair<Double?, Double?>,
): HistogramBucket? {
    val (low, high) = limits
    return if (low == null || high == null) null else HistogramBucket(row = row, low = low, high = high)
}

private fun List<HistogramBucket>.haveSameSize(): Boolean {
    val (first, second) = if (size > 1) this else listOf(first(), first())
    return first.size.isFinite() && abs(second.size - first.size) <= first.size * SAME_SIZE
}

private fun linearBuckets(
    buckets: List<HistogramBucket>,
    text: (Double) -> String,
    min: Double?,
    max: Double?,
): HistogramBuckets {
    val size = buckets.first().size
    val bounds = linearBounds(first = buckets.first().low, last = buckets.last(), size = size, min = min, max = max)
    val places = NumberPlaces(bounds)
    val count = ((bounds.max - bounds.min) / size).coerceIn(minimumValue = 1.0, maximumValue = MOST_EDGES).roundToInt()
    val edges = BucketEdges(places.window, count) { text(clean(bounds.min + it * size)) }
    return bucketsOn(places = places, edges = edges, buckets = buckets, text = text)
}

// The size of the buckets starts at the first one, so an offset does not cut it. Next to a very large number, the size
// can be smaller than the digits that a clean number has, and the end is then the one of the last bucket.
private fun linearBounds(
    first: Double,
    last: HistogramBucket,
    size: Double,
    min: Double?,
    max: Double?,
): Bounds {
    val full = Bounds(min = first, max = clean(last.low + size).takeIf { it > first } ?: last.high)
    val low = if (min == null) full.min else clean(first + roundUp(value = min - first, step = size))
    val high =
        if (max == null ||
            max == last.low
        ) {
            full.max
        } else {
            clean(first + roundDown(value = max - first, step = size))
        }
    return if (low < high) Bounds(min = low, max = high) else full
}

private fun growingBuckets(
    buckets: List<HistogramBucket>,
    text: (Double) -> String,
): HistogramBuckets {
    val ends = sequenceOf(buckets.first().low, buckets.last().high)
    val axis = logAxis(values = ends, limits = AxisLimits(), size = AxisLength(1.0, 1.0), base = GROWTH_BASE)
    return bucketsOn(
        places = NumberPlaces(axis.scale.bounds, GROWTH_BASE),
        edges = null,
        buckets = buckets,
        text = text,
    )
}

private fun equalBuckets(
    buckets: List<HistogramBucket>,
    text: (Double) -> String,
): HistogramBuckets {
    val places = NumberPlaces(Bounds(min = 0.0, max = buckets.size.toDouble()))
    val edges =
        BucketEdges(places.window, buckets.size) { text(buckets.getOrNull(it)?.low ?: buckets.last().high) }
    return HistogramBuckets(
        places = places,
        edges = edges,
        buckets = buckets,
        spans = buckets.indices.map { edges.placeOf(it)..edges.placeOf(it + 1) },
        text = text,
    )
}

private fun bucketsOn(
    places: NumberPlaces,
    edges: BucketEdges?,
    buckets: List<HistogramBucket>,
    text: (Double) -> String,
): HistogramBuckets =
    HistogramBuckets(
        places = places,
        edges = edges,
        buckets = buckets,
        spans = buckets.map { bucket -> listOf(bucket.low, bucket.high).map(places::nearest).run { first()..last() } },
        text = text,
    )

private fun NumberPlaces.nearest(value: Double): Long = placeOf(value) ?: window.first
