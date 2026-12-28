package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.raw
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.stacked
import org.dr460nf1r3.dragoneye.core.transform.texts

private const val LAST_LIMIT = "+Inf"

/**
 * Puts histograms next to each other. A bucket that one of them does not have gets the count 0. Null if there are none.
 * A row that ends where it starts is no bucket. Upstream keeps it, and it then takes the place of the last bucket,
 * which ends there too.
 * Ported from packages/grafana-data/src/transformations/transformers/histogram.ts of Grafana 13.4.0 (Apache-2.0).
 */
public fun joinHistograms(histograms: List<HistogramFields>): HistogramFields? {
    if (histograms.size < 2) return histograms.firstOrNull()
    val frames =
        histograms.map { Frame(refId = "", name = null, fields = listOf(it.xMax, it.xMin) + it.counts).withBuckets() }
    val joined = joinFrames(frames, isKey = { field, _ -> field.name == "xMax" })
    val fields = joined?.run { inOrderOfLimits().fields }.orEmpty()
    val (minima, counts) = fields.drop(1).partition { it.name == "xMin" }
    val xMax = fields.first()
    return HistogramFields(
        xMin = histograms.first().xMin.copy(column = firstOf(minima.map { it.column }, rows = xMax.column.size)),
        xMax = xMax,
        counts = counts.map { it.copy(column = Column.Numbers(it.numberValues().map { count -> count ?: 0.0 })) },
    )
}

private fun Frame.withBuckets(): Frame {
    val (ends, starts) = fields.map { it.column.raw }
    return rowsAt(ends.indices.filter { ends[it] != starts[it] }.toIntArray())
}

// The join leaves texts in the order in which it finds them, and `+Inf` would stand before the limits of the next one.
private fun Frame.inOrderOfLimits(): Frame {
    val limits =
        fields
            .first()
            .column
            .texts()
            .map { if (it == LAST_LIMIT) Double.POSITIVE_INFINITY else it?.toDoubleOrNull() }
    return if (limits.any { it == null }) this else rowsAt(limits.indices.sortedBy { limits[it] }.toIntArray())
}

// The limit of a bucket can be a text.
private fun firstOf(
    columns: List<Column>,
    rows: Int,
): Column {
    val all = stacked(columns)
    val values = all.raw
    val found =
        IntArray(rows) { row -> columns.indices.map { it * rows + row }.firstOrNull { values[it] != null } ?: -1 }
    return all.rowsAt(found)
}
