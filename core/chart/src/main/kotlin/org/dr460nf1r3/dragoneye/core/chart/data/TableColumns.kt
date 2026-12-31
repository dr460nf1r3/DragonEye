package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn.Sorting.ASCENDING
import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn.Sorting.DESCENDING
import org.dr460nf1r3.dragoneye.core.dashboard.fields.ROW_TABLES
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
    return shownTable(all, sort).columns
}

/** The fields with a column, in the order of the columns. */
internal fun List<PanelField>.visible(): List<PanelField> = filter { !it.isHidden }.sortedByDescending { it.hasTables }

/**
 * The columns of the fields of one frame, with their rows in this [order], which the [sort] gave them. The [footers]
 * are for the [visible] fields.
 */
internal fun tableColumns(
    fields: List<PanelField>,
    order: List<Int>,
    sort: List<Sort>,
    footers: List<List<FooterValue>>,
): List<TableColumn> {
    val colored = fields.find { (it.options.cell?.look as? Look.ColoredBackground)?.isWholeRow == true }
    return fields.visible().zip(footers) { field, footer ->
        val look = field.look()
        TableColumn(
            header = TableColumn.Header(title = field.name, sorting = sort.directionOf(field, fields)),
            style =
                (field.options.cell ?: CellStyle()).copy(
                    look = if (colored == null) look else look.onColoredRow(),
                    alignment = field.alignment(look),
                ),
            ranges = if (look is Look.Gauge) field.barRanges() else emptyList(),
            kind = field.kind,
            cells = LazyCells(order) { row -> field.tableCell(row, look, colored) },
            footer = footer,
        )
    }
}

private fun List<Sort>.directionOf(
    field: PanelField,
    all: List<PanelField>,
): TableColumn.Sorting? = find { all.called(it.column) === field }?.run { if (isDescending) DESCENDING else ASCENDING }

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

internal val PanelField.hasTables: Boolean get() = field.name == ROW_TABLES && field.column is Column.Nested

private fun PanelField.look(): Look {
    val chosen = options.cell?.look ?: Look.Plain
    return if (chosen == Look.Plain && field.column is Column.Nested && !hasTables) Look.Sparkline() else chosen
}

private fun PanelField.alignment(look: Look): Alignment {
    val chosen = options.cell?.alignment ?: Alignment.AUTO
    val isRight = field.column is Column.Numbers && look.hasText()
    return if (chosen == Alignment.AUTO) (if (isRight) Alignment.RIGHT else Alignment.LEFT) else chosen
}

private fun Look.hasText() = this == Look.Plain || this == Look.ColoredText || this is Look.ColoredBackground

private fun Look.onColoredRow() = if (hasRowColor() && this != Look.Links) Look.ColoredBackground() else this
