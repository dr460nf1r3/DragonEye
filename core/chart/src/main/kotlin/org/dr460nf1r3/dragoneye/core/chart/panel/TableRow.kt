package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.chart.data.TableCell
import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn

/** One row of the [columns], which stays the same while the table gets new data. */
@Immutable
internal class TableRow(
    val columns: StableList<TableColumn>,
    private val index: Int,
) {
    fun cellOf(column: TableColumn): TableCell = column.cells[index]
}
