package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.METRIC_NAME
import org.dr460nf1r3.dragoneye.core.dashboard.model.seriesText

private const val LIMIT = "le"

// Differences below this are errors of the calculation with floating point numbers.
private const val SMALLEST_COUNT = 1e-9
private val INFINITY = Regex("""([+-]?)inf(?:inity)?""", RegexOption.IGNORE_CASE)
private val LEADING_NUMBER =
    Regex("""^[ \t\r\n]*[+-]?(?:[0-9]+\.?[0-9]*|\.[0-9]+)(?:e[+-]?[0-9]+)?""", RegexOption.IGNORE_CASE)

/**
 * Makes one table for each histogram in the [series] of a Prometheus query, with a column for each bucket. Prometheus
 * counts a sample in all buckets above its value, so each column is the difference to the bucket below. In Grafana the
 * web frontend does this for the query format "heatmap", for each type of panel.
 * Ported from `packages/grafana-prometheus/src/result_transformer.ts` of the Prometheus plugin 13.2.5 for
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun bucketTables(series: List<Frame>): List<Frame> =
    series
        .map(::namedByLimit)
        .groupBy { frame -> (frame.counts().labels - LIMIT).values.joinToString(",") }
        .values
        .map { buckets -> tableOf(buckets.sortedBy { limitOf(it.name ?: it.counts().name) }) }

private fun Frame.counts(): Field = fields.first { it.column is Column.Numbers }

private fun Field.numbers(): List<Double?> = (column as? Column.Numbers)?.values.orEmpty()

// Grafana only names the series if the query has a legend.
private fun namedByLimit(series: Frame): Frame {
    val counts = series.counts()
    val limit = counts.labels[LIMIT]
    if (series.name != null || limit == null) return series
    val fields = series.fields.map { if (it === counts) it.copy(displayName = limit) else it }
    return series.copy(name = limit, fields = fields)
}

// A legend can have a text after the limit.
private fun limitOf(name: String): Double {
    val infinity = INFINITY.matchEntire(name)
    return when {
        infinity == null -> LEADING_NUMBER.find(name)?.run { value.toDoubleOrNull() } ?: Double.NaN
        infinity.groupValues[1] == "-" -> Double.NEGATIVE_INFINITY
        else -> Double.POSITIVE_INFINITY
    }
}

private fun tableOf(buckets: List<Frame>): Frame {
    val lowest = buckets.first()
    val time = lowest.fields.first { it.column is Column.Times }
    val rows = lowest.counts().numbers().size
    val counts = buckets.map { it.counts() }
    val differences =
        counts.zipWithNext { below, bucket ->
            val numbers =
                List(rows) { difference(count = bucket.numbers().getOrNull(it), below = below.numbers().getOrNull(it)) }
            bucket.copy(column = Column.Numbers(numbers))
        }
    val columns = (counts.take(1) + differences).map { it.copy(name = it.displayName ?: it.name) }
    return Frame(
        refId = lowest.refId,
        name = histogramName(lowest),
        fields = listOf(time) + columns,
        type = Frame.Type.HEATMAP_ROWS,
    )
}

private fun difference(
    count: Double?,
    below: Double?,
): Double {
    val difference = (count ?: 0.0) - (below?.takeUnless(Double::isNaN) ?: 0.0)
    return if (difference < SMALLEST_COUNT) 0.0 else difference
}

private fun histogramName(bucket: Frame): String? {
    val others = bucket.counts().labels - LIMIT
    return if ((others - METRIC_NAME).isEmpty()) bucket.name else seriesText(others)
}
