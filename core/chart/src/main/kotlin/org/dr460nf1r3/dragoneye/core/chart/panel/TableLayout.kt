package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn
import org.dr460nf1r3.dragoneye.core.chart.data.visibleColumns
import org.dr460nf1r3.dragoneye.core.ui.share.PictureNeeds
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

/** The places of the columns next to each other. */
@Stable
internal class TableLayout(
    val columns: StableList<TableColumn>,
    val widths: List<ColumnWidth>,
    private val scroll: ScrollState,
    private val available: Dp,
    private val density: Density,
) {
    private val edges = widths.runningFold(0f) { edge, width -> edge + width.total.value }
    val total: Dp = edges.last().dp

    val visible: IntRange by derivedStateOf {
        val from = with(density) { scroll.value.toDp() }
        visibleColumns(edges, from = from.value, length = available.value)
    }

    fun startOf(column: Int): Dp = edges[column].dp
}

/** Null until the texts of the [columns] are measured. */
@Composable
internal fun rememberTableLayout(
    columns: StableList<TableColumn>,
    scroll: ScrollState,
    available: Dp,
): TableLayout? {
    val density = LocalDensity.current
    val measured = rememberMeasured(columns) ?: return null
    PictureNeeds { DpSize(width = measured.widths.map { it.total }.sum() - available, height = 0.dp) }
    return remember(measured, scroll, available, density) {
        val widths = measured.widthsIn(available)
        TableLayout(
            columns = measured.columns,
            widths = widths,
            scroll = scroll,
            available = available,
            density = density,
        )
    }
}

/** One [cell] for each column that is in view. */
@Composable
internal fun ColumnRow(
    layout: TableLayout,
    modifier: Modifier = Modifier,
    cell: @Composable (column: TableColumn, width: ColumnWidth) -> Unit,
) {
    val visible = layout.visible
    Row(modifier.width(layout.total)) {
        Spacer(Modifier.width(layout.startOf(visible.first)))
        visible.forEach { index -> cell(layout.columns[index], layout.widths[index]) }
    }
}
