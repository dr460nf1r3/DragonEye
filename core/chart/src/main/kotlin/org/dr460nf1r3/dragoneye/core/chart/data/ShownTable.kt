package org.dr460nf1r3.dragoneye.core.chart.data

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

/**
 * The [columns] of a table after the choices of the user. The [order] has the row of the result for each of its rows.
 */
@Immutable
internal class ShownTable(
    val columns: StableList<TableColumn>,
    val order: List<Int>,
    private val rowsOfResult: Int,
) {
    /** The filters of the user hide each row. */
    val isWithoutMatch: Boolean get() = order.isEmpty() && rowsOfResult > 0
}

/** The [sort] of the panel applies until the user chooses another one. All [fields] belong to one frame. */
internal fun shownTable(
    fields: List<PanelField>,
    sort: List<Sort>,
    choices: TableChoices = TableChoices(),
): ShownTable {
    val chosen = choices.sort?.takeIf { own -> fields.any { it.isCalled(own.column) } }
    val applied = if (chosen == null) sort else listOf(chosen)
    val matching = matchingRows(fields, choices)
    val order = rowOrder(fields, applied, matching)
    val footers = footersOf(fields.visible(), matching)
    val columns = tableColumns(fields = fields, order = order, sort = applied, footers = footers)
    return ShownTable(columns = StableList(columns), order = order, rowsOfResult = fields.rows().count())
}
