package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.CellValue
import org.dr460nf1r3.dragoneye.core.chart.format.NATURAL_ORDER
import org.dr460nf1r3.dragoneye.core.chart.format.cells
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Coloring
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort

/**
 * The columns that the table shows, with their rows in the order of the [sort].
 * Ported from packages/grafana-ui/src/components/Table/TableNG/utils.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun tableColumns(
    fields: List<PanelField>,
    frame: Frame,
    sort: List<Sort>,
): List<TableColumn> {
    val shown = fields.filter { it.frame === frame }
    val order = rowOrder(shown, sort)
    return shown
        .filter { it.options.cell?.isHidden != true }
        .map { field ->
            val cells = field.field.column.cells()
            TableColumn(
                name = field.name,
                isNumeric = field.field.column is Column.Numbers,
                coloring = field.options.cell?.coloring ?: Coloring.NONE,
                cells = order.map { row -> field.display.show(cells[row]) },
            )
        }
}

private fun rowOrder(
    fields: List<PanelField>,
    sort: List<Sort>,
): List<Int> {
    val comparators =
        sort.mapNotNull { (name, isDescending) ->
            fields.find { it.name == name || it.field.name == name }?.rowComparator(isDescending)
        }
    val rows = fields.minOfOrNull { it.cellCount() } ?: 0
    return comparators.reduceOrNull { first, second -> first.then(second) }?.let((0..<rows)::sortedWith)
        ?: (0..<rows).toList()
}

private fun PanelField.cellCount(): Int = field.column.cells().size

private fun PanelField.rowComparator(isDescending: Boolean): Comparator<Int> {
    val cells = field.column.cells()
    val comparator = compareBy(CELL_ORDER) { row: Int -> cells[row] }
    return if (isDescending) comparator.reversed() else comparator
}

// All cells of a column have the same type. A missing one is the lowest.
private val CELL_ORDER: Comparator<CellValue> =
    compareBy<CellValue>({ it != CellValue.Missing }, { it.number() })
        .thenBy(NATURAL_ORDER) { (it as? CellValue.Text)?.value.orEmpty() }

private fun CellValue.number(): Double? =
    when (this) {
        is CellValue.Number -> value
        is CellValue.Time -> epochMilliseconds.toDouble()
        is CellValue.Flag -> if (isTrue) 1.0 else 0.0
        is CellValue.Text, CellValue.Missing -> null
    }
