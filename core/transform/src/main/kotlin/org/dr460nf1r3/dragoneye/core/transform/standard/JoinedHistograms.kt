package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/**
 * Puts histograms next to each other. A bucket that one of them does not have gets the count 0. Null if there are none.
 * Ported from packages/grafana-data/src/transformations/transformers/histogram.ts of Grafana 13.4.0 (Apache-2.0).
 */
public fun joinHistograms(histograms: List<HistogramFields>): HistogramFields? {
    if (histograms.size < 2) return histograms.firstOrNull()
    val frames = histograms.map { Frame(refId = "", name = null, fields = listOf(it.xMax, it.xMin) + it.counts) }
    val fields = joinFrames(frames, isKey = { field, _ -> field.name == "xMax" })?.fields.orEmpty()
    val (minima, counts) = fields.drop(1).partition { it.name == "xMin" }
    val lower = minima.map { it.numberValues() }
    val xMax = fields.first()
    val firstLower = List(xMax.column.size) { row -> lower.firstNotNullOfOrNull { it[row] } }
    return HistogramFields(
        xMin = histograms.first().xMin.copy(column = Column.Numbers(firstLower)),
        xMax = xMax,
        counts = counts.map { it.copy(column = Column.Numbers(it.numberValues().map { count -> count ?: 0.0 })) },
    )
}
