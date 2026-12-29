package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.stacked
import org.dr460nf1r3.dragoneye.core.transform.standard.dynamicRefId
import org.dr460nf1r3.dragoneye.core.transform.standard.fieldNamed
import org.dr460nf1r3.dragoneye.core.transform.stepWith

private const val ID = "joinByLabels"

/**
 * Makes one table of all series. It has a column for each value of one label and a row for each set of the others.
 *
 * Grafana shows a problem as a table with the text of the error. Here, it is the error of the panel.
 *
 * Ported from public/app/features/transformers/joinByLabels/joinByLabels.ts and
 * public/app/features/transformers/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal val JOIN_BY_LABELS: StepReader =
    stepWith<JoinByLabelsOptions> { frames, _ ->
        if (frames.isEmpty()) {
            frames
        } else {
            listOf(joined(frames).copy(refId = refId ?: dynamicRefId(ID, frames)))
        }
    }

private fun JoinByLabelsOptions.joined(frames: List<Frame>): Frame {
    val labels = frames.flatMap { it.fields }.flatMapTo(linkedSetOf()) { it.labels.keys }
    val column = value.orEmpty()
    val problem =
        when {
            column.isEmpty() -> "No value label configured"
            labels.isEmpty() -> "No labels in result"
            column !in labels -> "Value label not found"
            else -> null
        }
    if (problem != null) throw TransformationProblem(problem)
    val chosen = if (join.isNullOrEmpty()) labels.toList() else join
    val keys = chosen.filter { it != column }
    return tableOf(series = frames.flatMap { it.fields }.filter(Field::isSeries), column = column, keys = keys)
}

private fun Field.isSeries() = labels.isNotEmpty() && this.column !is Column.Times

private fun tableOf(
    series: List<Field>,
    column: String,
    keys: List<String>,
): Frame {
    val names = series.map { it.labels[column].orEmpty() }.distinct()
    val groups = series.groupBy { field -> keys.map(field.labels::get) }
    val cells = groups.mapValues { (_, fields) -> fields.groupBy { it.labels[column].orEmpty() } }
    val heights =
        cells.mapValues { (_, columns) ->
            columns.values.maxOf { it.sumOf { field -> field.column.size } }.coerceAtLeast(1)
        }
    checkSize(rows = heights.values.sumOf(Int::toLong), columns = keys.size + names.size)
    val keyFields =
        keys.mapIndexed { index, key ->
            fieldNamed(key, Column.Texts(heights.flatMap { (values, height) -> List(height) { values[index] } }))
        }
    val valueFields =
        names.map { name ->
            val parts = cells.map { (values, columns) -> columns[name].orEmpty() to heights.getValue(values) }
            fieldNamed(name, columnOf(parts))
        }
    return Frame(refId = "", name = null, fields = keyFields + valueFields)
}

// Each part has the fields of one set of labels and the number of rows that this set has in the table.
private fun columnOf(parts: List<Pair<List<Field>, Int>>): Column {
    var start = 0
    val rows =
        parts.flatMap { (fields, height) ->
            val size = fields.sumOf { it.column.size }
            val first = start
            start += size
            List(height) { if (it < size) first + it else -1 }
        }
    return stacked(parts.flatMap { (fields, _) -> fields.map { it.column } }).rowsAt(rows.toIntArray())
}
