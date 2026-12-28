package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

private const val PLACES_OF_SIZE = 6
private const val COUNT_NAME = "count"
private const val MOST_DENSE_BUCKETS = 1_000

// A bucket of the same schema can differ from the next one in the last digits.
private const val NEARLY_ONE = 0.999999
private val MIN_NAMES = setOf("xMin", "BucketMin")
private val MAX_NAMES = setOf("xMax", "BucketMax")

/**
 * Finds the limits and the counts in a frame that has them already. A heatmap gives the sum of all times for each
 * bucket. Null if the frame has other fields.
 * Ported from packages/grafana-data/src/transformations/transformers/histogram.ts of Grafana 13.4.0 (Apache-2.0).
 */
public fun histogramFieldsOf(frame: Frame): HistogramFields? =
    when {
        frame.type == Frame.Type.HEATMAP_CELLS -> cellBuckets(frame)
        frame.type == Frame.Type.HEATMAP_ROWS -> rowBuckets(frame)
        else -> namedBuckets(frame)
    }

private fun cellBuckets(frame: Frame): HistogramFields? {
    val byName = frame.fields.associateBy { it.name }
    val yMin = byName["yMin"]
    val yMax = byName["yMax"]
    val count = byName[COUNT_NAME]
    if (yMin == null || yMax == null || count == null) return null
    val buckets = denseBuckets(minima = yMin.numbersInOrder(), maxima = yMax.numbersInOrder())
    val sums = LinkedHashMap<Double, Double>()
    buckets.forEach { (_, max) -> sums[max] = 0.0 }
    yMax.numberValues().zip(count.numberValues()).forEach { (max, value) ->
        if (max != null) sums.computeIfPresent(max) { _, sum -> sum + (value ?: 0.0) }
    }
    return HistogramFields(
        xMin = yMin.copy(name = "xMin", column = Column.Numbers(buckets.map { it.first })),
        xMax = yMax.copy(name = "xMax", column = Column.Numbers(buckets.map { it.second })),
        counts = listOf(count.copy(column = Column.Numbers(buckets.map { sums[it.second] }))),
    )
}

internal fun Field.numberValues(): List<Double?> = (column as? Column.Numbers)?.values.orEmpty()

private fun Field.numbersInOrder() = numberValues().filterNotNullTo(HashSet()).sorted()

// The buckets grow by a factor. The source leaves out the empty ones, and a chart needs them.
private fun denseBuckets(
    minima: List<Double>,
    maxima: List<Double>,
): List<Pair<Double, Double>> {
    val known = minima.zip(maxima)
    val factor = known.firstOrNull()?.let { (min, max) -> max / min } ?: return emptyList()
    return known.zip(known.drop(1) + null).fold(emptyList()) { dense, (bucket, next) ->
        if (dense.size >= MOST_DENSE_BUCKETS) {
            dense
        } else {
            val limit = (next?.second ?: Double.NEGATIVE_INFINITY) * NEARLY_ONE
            val gap =
                generateSequence(bucket) { (min, max) -> min * factor to max * factor }
                    .drop(1)
                    .take(MOST_DENSE_BUCKETS - dense.size - 1)
                    .takeWhile { (_, max) -> max < limit }
            dense + bucket + gap
        }
    }
}

// The bars end at the right limit, so one more bucket gives the axis the room for the last one.
private fun rowBuckets(frame: Frame): HistogramFields? {
    val model = frame.fields.getOrNull(1)
    val buckets = frame.fields.filter { it.column is Column.Numbers }
    val maxima = buckets.map { it.name }
    val last = maxima.lastOrNull() ?: "0"
    val counts = buckets.map { bucket -> bucket.numberValues().sumOf { it ?: 0.0 } }
    return model?.run {
        HistogramFields(
            xMin = copy(name = "xMin", column = Column.Texts(listOf("0") + maxima)),
            xMax = copy(name = "xMax", column = Column.Texts(maxima + last)),
            counts = listOf(copy(name = COUNT_NAME, column = Column.Numbers(counts + 0.0))),
        )
    }
}

private fun namedBuckets(frame: Frame): HistogramFields? {
    val min = frame.fields.findLast { it.name in MIN_NAMES }
    val max = frame.fields.findLast { it.name in MAX_NAMES }
    val counts = frame.fields.filter { it.column is Column.Numbers && it.name !in MIN_NAMES + MAX_NAMES }
    val xMin = min ?: max?.moved("xMin", steps = -1)
    val xMax = max ?: min?.moved("xMax", steps = 1)
    return if (xMin == null || xMax == null ||
        counts.isEmpty()
    ) {
        null
    } else {
        HistogramFields(xMin = xMin, xMax = xMax, counts = counts)
    }
}

private fun Field.moved(
    name: String,
    steps: Int,
): Field? {
    val values = numberValues()
    val (first, second) = values.take(2).takeIf { it.size == 2 } ?: return null
    val size = roundedTo((second ?: 0.0) - (first ?: 0.0), PLACES_OF_SIZE)
    return copy(name = name, column = Column.Numbers(values.map { it?.plus(size * steps) }))
}
