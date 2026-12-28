package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.CellValue
import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText
import org.dr460nf1r3.dragoneye.core.chart.format.NATURAL_ORDER
import org.dr460nf1r3.dragoneye.core.chart.format.cells
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Alignment
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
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
    val visible = shown.filter { !it.isHidden }
    val rowColors = visible.firstNotNullOfOrNull { it.rowColors() }
    return visible.zip(footersOf(visible)) { field, footer ->
        val style = field.options.cell ?: CellStyle()
        val look = style.look ?: Look.Plain
        val cells = field.field.column.cells()
        TableColumn(
            name = if (style.isHeaderHidden == true) "" else field.name,
            look = if (rowColors != null && look !is Look.ColoredBackground) look.onColoredRow() else look,
            alignment = field.alignment(style, look),
            width = style.width?.takeIf { it > 0 },
            minWidth = style.minWidth,
            isWrapped = style.isWrapped == true,
            ranges = if (look is Look.Gauge) field.gaugeRanges() else emptyList(),
            cells =
                order.map { row ->
                    val cell =
                        field.tableCell(cells[row], look).run {
                            copy(point = field.pointAt(row = row, cell = cells[row], text = display.text))
                        }
                    if (rowColors != null && look.hasRowColor()) cell.copy(color = rowColors[row]) else cell
                },
            footer = footer,
        )
    }
}

private fun PanelField.alignment(
    style: CellStyle,
    look: Look,
): Alignment {
    val chosen = style.alignment ?: Alignment.AUTO
    val isRight = field.column is Column.Numbers && look != Look.Pill
    return if (chosen == Alignment.AUTO) (if (isRight) Alignment.RIGHT else Alignment.LEFT) else chosen
}

private fun PanelField.rowColors(): List<ChartColor?>? {
    val look = options.cell?.look as? Look.ColoredBackground
    return if (look?.isWholeRow == true) field.column.cells().map { display.show(it).meaning() } else null
}

private fun DisplayText.meaning(): ChartColor.Meaning? = severity?.let { ChartColor.Meaning(it) }

private fun Look.hasRowColor() = this == Look.Plain || this == Look.ColoredText

private fun Look.onColoredRow() = if (hasRowColor()) Look.ColoredBackground() else this

private fun PanelField.tableCell(
    cell: CellValue,
    look: Look,
): TableCell {
    val text = display.show(cell)
    val meaning = text.meaning()
    return TableCell(
        display = text,
        color = if (look is Look.Gauge) meaning ?: ownColor() else meaning.takeIf { look != Look.Plain },
        pills = if (look == Look.Pill) pillsOf(cell) else emptyList(),
    )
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
