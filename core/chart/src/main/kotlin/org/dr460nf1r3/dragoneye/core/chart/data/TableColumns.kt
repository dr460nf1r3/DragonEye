package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.ROW_TABLES
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.links.resolvedLinks
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Alignment
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort

/**
 * The columns that the table shows, with their rows in the order of the [sort]. The tables of the rows are in the first
 * column. A cell is only calculated when it is read, because a table can have millions of them.
 * Ported from packages/grafana-ui/src/components/Table/TableNG/utils.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun tableColumns(
    fields: List<PanelField>,
    frame: Frame,
    sort: List<Sort>,
): List<TableColumn> {
    val all = fields.filter { it.frame === frame }
    return tableColumns(all, rowOrder(all, sort))
}

/** The columns of the fields of one frame, with their rows in this [order]. */
internal fun tableColumns(
    fields: List<PanelField>,
    order: List<Int>,
): List<TableColumn> {
    val visible = fields.filter { !it.isHidden }.sortedByDescending { it.hasTables }
    val colored = fields.find { (it.options.cell?.look as? Look.ColoredBackground)?.isWholeRow == true }
    return visible.zip(footersOf(visible)) { field, footer ->
        val look = field.look()
        TableColumn(
            title = field.name,
            style =
                (field.options.cell ?: CellStyle()).copy(
                    look = if (colored == null) look else look.onColoredRow(),
                    alignment = field.alignment(look),
                ),
            ranges = if (look is Look.Gauge) field.barRanges() else emptyList(),
            kind = field.kind,
            cells =
                LazyCells(order) { row ->
                    field.tableCell(row, look, colored)
                },
            footer = footer,
        )
    }
}

private class LazyCells(
    private val order: List<Int>,
    private val cellOf: (Int) -> TableCell,
) : AbstractList<TableCell>() {
    override val size: Int get() = order.size

    override fun get(index: Int): TableCell = cellOf(order[index])
}

private val PanelField.kind: TableColumn.Kind
    get() =
        when {
            hasTables -> TableColumn.Kind.TABLES
            field.column is Column.Texts -> TableColumn.Kind.TEXTS
            else -> TableColumn.Kind.VALUES
        }

private val PanelField.hasTables: Boolean get() = field.name == ROW_TABLES && field.column is Column.Nested

private fun PanelField.look(): Look {
    val chosen = options.cell?.look ?: Look.Plain
    return if (chosen == Look.Plain && field.column is Column.Nested && !hasTables) Look.Sparkline() else chosen
}

private fun PanelField.alignment(look: Look): Alignment {
    val chosen = options.cell?.alignment ?: Alignment.AUTO
    val isRight = field.column is Column.Numbers && look.hasText()
    return if (chosen == Alignment.AUTO) (if (isRight) Alignment.RIGHT else Alignment.LEFT) else chosen
}

private fun PanelField.colorAt(row: Int): ChartColor? = display.show(field.column.cellAt(row)).color

private fun Look.hasText() = this == Look.Plain || this == Look.ColoredText || this is Look.ColoredBackground

private fun Look.hasRowColor() = this == Look.Plain || this == Look.ColoredText || this == Look.Links

private fun Look.onColoredRow() = if (hasRowColor() && this != Look.Links) Look.ColoredBackground() else this

internal fun PanelField.tableCell(
    row: Int,
    look: Look,
    colored: PanelField? = null,
): TableCell {
    val cell = field.column.cellAt(row)
    val frames = (cell as? CellValue.Nested)?.frames.orEmpty()
    val number = frames.singleOrNull()?.value?.let(CellValue::Number)
    val text = display.show(if (cell is CellValue.Nested) number ?: CellValue.Missing else cell)
    val isDrawn = look is Look.Gauge || look is Look.Sparkline
    return TableCell(
        display = text,
        color =
            when {
                colored != null && look.hasRowColor() -> colored.colorAt(row)
                isDrawn -> text.color ?: ownColor()
                else -> text.color.takeIf { look != Look.Plain }
            },
        pills = if (look == Look.Pill) pillsOf(cell) else emptyList(),
        tables = if (hasTables) frames else emptyList(),
        course = if (look is Look.Sparkline) frames.firstOrNull() else null,
        links = { pointAt(row, text)?.resolvedLinks().orEmpty() },
    )
}

/**
 * The first times and numbers of the frame, or null if it is not a series.
 * Ported from packages/grafana-ui/src/components/Table/TableNG/utils.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun Frame.trend(): List<TimedValue<Double>>? {
    val times = times().orEmpty()
    val numbers = fields.firstNotNullOfOrNull { it.column as? Column.Numbers }?.values.orEmpty()
    val samples =
        times.asSequence().zip(numbers.asSequence()) { time, value ->
            time?.let { TimedValue(it, value?.takeIf(Double::isFinite)) }
        }
    val course = samples.filterNotNull().sortedBy { it.time }.toList()
    return course.ifEmpty { null }
}
