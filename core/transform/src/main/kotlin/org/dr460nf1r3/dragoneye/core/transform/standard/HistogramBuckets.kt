package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainNumber
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.TooManyRowsProblem
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem
import org.dr460nf1r3.dragoneye.core.transform.checkSize

private const val PLACES_OF_BUCKET = 9

/**
 * Counts the values of all number fields. Null if there is no such field or if the result is too large for the
 * memory.
 * Ported from packages/grafana-data/src/transformations/transformers/histogram.ts of Grafana 13.4.0 (Apache-2.0).
 */
public fun buildHistogram(
    frames: List<Frame>,
    options: HistogramOptions = HistogramOptions(),
): HistogramFields? =
    try {
        histogramOf(frames, options)
    } catch (_: TooManyRowsProblem) {
        null
    } catch (_: TransformationProblem) {
        null
    }

/**
 * As [buildHistogram], but a result that is too large stops the step. Values that are equal get buckets of the size 1,
 * and values with a very large range get a larger size than upstream has. There, both have no size and one bucket
 * without limits.
 * Ported from packages/grafana-data/src/transformations/transformers/histogram.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun histogramOf(
    frames: List<Frame>,
    options: HistogramOptions,
): HistogramFields? {
    val fields = frames.flatMap { it.fields }.filter { it.column is Column.Numbers }
    if (fields.isEmpty()) return null
    val values = fields.map(::countedValues)
    val size = options.bucketSize?.takeIf { it > 0 } ?: bucketSizeFor(values.flatten().sorted(), options.bucketCount)
    val counts = values.map { bucketCounts(it, size, options.bucketOffset) }
    val buckets = counts.flatMapTo(HashSet()) { it.keys }.sorted()
    checkSize(rows = buckets.size.toLong(), columns = fields.size + 2)
    val columns = counts.map { count -> buckets.map { (count[it] ?: 0).toDouble() } }
    val limits = limitFieldOf(fields, size)
    return HistogramFields(
        xMin = limits.copy(name = "xMin", column = Column.Numbers(buckets)),
        xMax = limits.copy(name = "xMax", column = Column.Numbers(buckets.map { it + size })),
        counts =
            if (options.isCombined) {
                val sums = List(buckets.size) { bucket -> columns.sumOf { it[bucket] } }
                listOf(countFieldOf(fields.first(), sums).combined())
            } else {
                fields.zip(columns, ::countFieldOf)
            },
    )
}

private fun countedValues(field: Field): List<Double> {
    val missing = field.options.noValue?.let(::scriptNumber)
    return (field.column as Column.Numbers).values.mapNotNull { it ?: missing }.filter(Double::isFinite)
}

private fun bucketCounts(
    values: List<Double>,
    size: Double,
    offset: Double,
): Map<Double, Int> =
    values
        .groupingBy { roundedTo(roundedDownTo(value = it - offset, increment = size) + offset, PLACES_OF_BUCKET) + 0.0 }
        .eachCount()

private fun limitFieldOf(
    fields: List<Field>,
    size: Double,
): Field {
    val model = fields.firstOrNull { !it.options.unit.isNullOrEmpty() }
    val options = model?.options ?: fieldNamed("", Column.Numbers(emptyList())).options
    val fraction = plainNumber(size).substringAfter('.', missingDelimiterValue = "")
    val decimals = fraction.length.takeIf { it > 0 && fraction.all(Char::isDigit) }
    return Field(
        name = "",
        labels = emptyMap(),
        displayName = model?.displayName,
        column = Column.Numbers(emptyList()),
        options = options.copy(decimals = decimals ?: options.decimals),
    )
}

private fun countFieldOf(
    field: Field,
    counts: List<Double>,
): Field {
    val options = field.options.copy(unit = field.options.unit?.takeIf { it == "short" })
    return field.copy(column = Column.Numbers(counts), options = options)
}

private fun Field.combined() =
    copy(
        name = "count",
        labels = emptyMap(),
        displayName = "Count",
        options = options.copy(displayName = null),
    )
