package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.calculationOf
import org.dr460nf1r3.dragoneye.core.dashboard.fields.reduced
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.standard.fieldNamed
import org.dr460nf1r3.dragoneye.core.transform.standard.isAscending
import org.dr460nf1r3.dragoneye.core.transform.standard.isTimeSeries
import org.dr460nf1r3.dragoneye.core.transform.stepWith

private const val LAST = "lastNotNull"

/** The options of the transformation `timeSeriesTable` for one query. The [stat] is the value of a series. */
@Serializable
internal data class TrendOptions(
    val stat: String = LAST,
    val timeField: String = "",
)

/**
 * One table for each query, with a row for each series. A row has the labels, and the series itself in a cell.
 * Ported from public/app/features/transformers/timeSeriesTable/timeSeriesTableTransformer.ts of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
internal val TIME_SERIES_TABLE =
    stepWith<Map<String, TrendOptions>> { frames, _ ->
        val (series, others) = frames.partition(Frame::isTimeSeries)
        others +
            series.groupBy(Frame::refId).map { (refId, members) ->
                members.asTable(refId, options = get(refId) ?: TrendOptions())
            }
    }

private fun List<Frame>.asTable(
    refId: String,
    options: TrendOptions,
): Frame {
    val rows = flatMap { frame -> frame.fields.filter { it.column is Column.Numbers }.map { frame to it } }
    val labels = rows.flatMap { (_, field) -> field.labels.keys }.distinct()
    checkSize(rows = rows.size.toLong(), columns = labels.size + 1)
    val texts =
        labels.map { label ->
            fieldNamed(label, Column.Texts(rows.map { (_, field) -> field.labels[label].orEmpty() }))
        }
    val trends = rows.map { (frame, field) -> trendOf(frame, field, options)?.let(::listOf) }
    return Frame(refId = refId, name = null, fields = texts + fieldNamed("Trend #$refId", Column.Nested(trends)))
}

private fun trendOf(
    frame: Frame,
    field: Field,
    options: TrendOptions,
): Frame? {
    val time =
        frame.fields.find { if (options.timeField.isEmpty()) it.column.isAscending() else it.name == options.timeField }
    val value = calculationOf(options.stat)?.let { field.column.reduced(it) as? CellValue.Number }
    return time?.let { Frame(refId = frame.refId, name = null, fields = listOf(it, field), value = value?.value) }
}
