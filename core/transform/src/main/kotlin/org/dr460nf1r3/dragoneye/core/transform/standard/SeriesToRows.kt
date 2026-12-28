package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.rows
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.stacked
import org.dr460nf1r3.dragoneye.core.transform.stepWith
import java.util.Collections

private const val TIME_NAME = "Time"
private const val METRIC_NAME = "Metric"
private const val MOST_COMPARISONS = 100

@Serializable
internal data class SeriesToRows(
    val refId: String? = null,
)

/**
 * Puts all series below each other, with their names in a column of its own and the newest row first.
 * Ported from packages/grafana-data/src/transformations/transformers/seriesToRows.ts and
 * packages/grafana-data/src/dataframe/utils.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal val SERIES_TO_ROWS =
    stepWith<SeriesToRows> { frames, _ ->
        val filled = frames.filter { it.rows > 0 }
        when {
            frames.isEmpty() -> frames
            filled.all(Frame::isTimeSeries) -> listOf(filled.asRows(refId ?: dynamicRefId("seriesToRows", filled)))
            else -> filled.withStaticRefId(refId)
        }
    }

/** A frame whose times are not in order is a table. */
internal fun Frame.isTimeSeries(): Boolean =
    fields.any { it.column is Column.Numbers } && fields.any { it.column.isAscending() }

internal fun Column.isAscending(): Boolean =
    this is Column.Times &&
        epochMilliseconds.take(MOST_COMPARISONS).zipWithNext().all { (time, next) ->
            time == null || next?.let { it > time } == true
        }

private fun List<Frame>.asRows(refId: String): Frame {
    if (isEmpty()) return Frame(refId = refId, name = null, fields = emptyList())
    checkSize(rows = sumOf { it.rows.toLong() }, columns = 3)
    val times = map { frame -> frame.fields.last { it.column is Column.Times } }
    val values = zip(times) { frame, time -> frame.fields[if (time === frame.fields.first()) 1 else 0] }
    val time = below(times, flatMap { it.fields }.first { it.column is Column.Times }, TIME_NAME)
    val metric = flatMap { frame -> Collections.nCopies(frame.rows, displayNameOf(frame)) }
    val value = below(values, flatMap { it.fields }.first { it.column !is Column.Times }, VALUE_NAME)
    val timeFields = listOf(time, fieldNamed(METRIC_NAME, Column.Texts(metric)))
    val isTimeFirst = first().fields.first().column is Column.Times
    val fields = if (isTimeFirst) timeFields + value else listOf(value) + timeFields
    val order = fields.first().column.run { sortedRows(listOf(rowOrder(isDescending = true))) }
    return Frame(refId = refId, name = null, fields = fields).rowsAt(order)
}

private fun below(
    fields: List<Field>,
    model: Field,
    name: String,
) = fieldNamed(name, stacked(fields.map { it.column }), model.options.copy(displayName = null))

internal fun fieldNamed(
    name: String,
    column: Column,
    options: FieldOptions = FieldOptions(),
): Field = Field(name = name, labels = emptyMap(), displayName = null, column = column, options = options)
