package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.fields.calculationOf
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.matches
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem
import org.dr460nf1r3.dragoneye.core.transform.rows

private const val WITHOUT_NULLS = "connected"
private const val NULLS_AS_ZERO = "null as zero"

/**
 * Reduces the cells of each row.
 * Ported from packages/grafana-data/src/transformations/transformers/calculateField.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun CalculateOptions.Row.values(frames: List<Frame>): ValueSource {
    if (calculationOf(reducer) == null) throw TransformationProblem("Unknown reducer: $reducer")
    val matcher = if (include.isEmpty()) Matcher.ByType(ColumnType.NUMBER) else Matcher.ByNames(include)
    return { frame ->
        val columns = frame.fields.filter { matcher.matches(it, frame, frames) }.map { it.column }
        reducedColumn(parts = rowsOf(columns, frame.rows), id = reducer, source = Column.Numbers(emptyList()))
    }
}

private fun CalculateOptions.Row.rowsOf(
    columns: List<Column>,
    size: Int,
): List<Column> =
    if (columns.isNotEmpty() && columns.all { it is Column.Texts }) {
        List(size) { row -> Column.Texts(columns.map { it.cellAt(row).plainText() }) }
    } else {
        val numbers = columns.map(Column::numericCells)
        List(size) { row -> Column.Numbers(withoutNulls(numbers.map { it[row] })) }
    }

private fun CalculateOptions.Row.withoutNulls(row: List<Double?>): List<Double?> =
    when (nullValueMode) {
        WITHOUT_NULLS -> row.filterNotNull()
        NULLS_AS_ZERO -> row.map { it ?: 0.0 }
        else -> row
    }
