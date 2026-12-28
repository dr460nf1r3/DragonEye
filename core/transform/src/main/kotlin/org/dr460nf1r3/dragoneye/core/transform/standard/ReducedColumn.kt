package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.calculationOf
import org.dr460nf1r3.dragoneye.core.dashboard.fields.columnOf
import org.dr460nf1r3.dragoneye.core.dashboard.fields.reduced
import org.dr460nf1r3.dragoneye.core.dashboard.fields.type
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType

/**
 * One cell for each of the [parts], which have the type of the [source]. The cells have no values if the app does not
 * know the calculation with this [id]. A list of values becomes a text, and a duration between two times is a number.
 * Ported from packages/grafana-data/src/transformations/fieldReducer.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun reducedColumn(
    parts: List<Column>,
    id: String,
    source: Column,
): Column {
    val calculation = calculationOf(id)
    val cells = parts.map { if (calculation == null) CellValue.Missing else it.reduced(calculation) }
    return columnOf(cells, cells.firstOrNull { it != CellValue.Missing }?.columnType ?: source.type)
}

private val CellValue.columnType: ColumnType?
    get() =
        when (this) {
            is CellValue.Number -> ColumnType.NUMBER
            is CellValue.Time -> ColumnType.TIME
            is CellValue.Text, is CellValue.Several -> ColumnType.STRING
            is CellValue.Flag -> ColumnType.BOOLEAN
            is CellValue.Nested -> ColumnType.NESTED
            CellValue.Missing -> null
        }
