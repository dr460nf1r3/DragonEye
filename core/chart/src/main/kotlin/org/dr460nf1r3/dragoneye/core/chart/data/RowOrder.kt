package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.NATURAL_ORDER
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cells
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort

/**
 * These [rows] of the table in the order of the [sort].
 * Ported from packages/grafana-ui/src/components/Table/TableNG/utils.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun rowOrder(
    fields: List<PanelField>,
    sort: List<Sort>,
    rows: List<Int> = fields.rows().toList(),
): List<Int> {
    val comparators =
        sort.mapNotNull { (name, isDescending) ->
            fields.called(name)?.rowComparator(isDescending)
        }
    return comparators.reduceOrNull { first, second -> first.then(second) }?.let(rows::sortedWith) ?: rows
}

/** The column with this title, or else the one that had the [name] in the result. */
internal fun List<PanelField>.called(name: String): PanelField? =
    find { it.name == name } ?: find { it.field.name == name }

internal fun List<PanelField>.rows(): IntRange = 0..<(minOfOrNull { it.field.column.size } ?: 0)

private fun PanelField.rowComparator(isDescending: Boolean): Comparator<Int> {
    val column = field.column
    val cells = column.cells()
    val comparator: Comparator<Int> =
        when (column) {
            is Column.Texts -> compareBy(NATURAL_ORDER) { row -> column.values[row].orEmpty() }
            is Column.Nested -> compareBy { row -> cells[row].number() ?: 0.0 }
            is Column.Numbers, is Column.Times, is Column.Booleans -> compareBy { row -> cells[row].number() }
        }
    return if (isDescending) comparator.reversed() else comparator
}

// A missing number is the lowest one.
private fun CellValue.number(): Double? =
    when (this) {
        is CellValue.Number -> value
        is CellValue.Time -> epochMilliseconds.toDouble()
        is CellValue.Flag -> if (isTrue) 1.0 else 0.0
        is CellValue.Nested -> frames.singleOrNull()?.value
        is CellValue.Text, is CellValue.Several, CellValue.Missing -> null
    }
