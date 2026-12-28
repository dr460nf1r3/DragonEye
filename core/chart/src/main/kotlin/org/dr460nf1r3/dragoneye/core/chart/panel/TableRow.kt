package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.chart.data.TableCell
import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

/** One row of the [columns], which stays the same while the table gets new data. It makes each of its cells once. */
@Immutable
internal class TableRow(
    val columns: StableList<TableColumn>,
    private val index: Int,
) {
    private val cells = mutableMapOf<TableColumn, TableCell>()

    fun cellOf(column: TableColumn): TableCell = cells.getOrPut(column) { column.cells[index] }
}
