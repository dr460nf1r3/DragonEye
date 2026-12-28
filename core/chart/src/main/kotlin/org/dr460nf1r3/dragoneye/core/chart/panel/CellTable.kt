package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Alignment
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.CellHeight
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

/** All columns have the same height in a row, and the table scrolls if they do not fit next to each other. */
@Composable
internal fun CellTable(
    columns: StableList<TableColumn>,
    content: PanelContent.Table,
    onPoint: ((DataPoint) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier) {
        val widths = rememberColumnWidths(columns, maxWidth)
        val total = widths.fold(0.dp, Dp::plus)
        val rowHeight = content.cellHeight.minimum()
        Column(Modifier.horizontalScroll(rememberScrollState())) {
            if (content.hasHeader) {
                Row {
                    columns.zip(widths).forEach { (column, width) -> HeaderCell(column, Modifier.width(width)) }
                }
                HorizontalDivider(Modifier.width(total))
            }
            LazyColumn(Modifier.weight(1f, fill = false)) {
                items(columns.maxOf { it.cells.size }) { row ->
                    Row(Modifier.height(IntrinsicSize.Min).heightIn(min = rowHeight)) {
                        columns.zip(widths).forEach { (column, width) ->
                            val cell = column.cells[row]
                            Cell(
                                cell = cell,
                                column = column,
                                isLink = cell.point != null && onPoint != null,
                                modifier =
                                    Modifier
                                        .width(width)
                                        .heightIn(min = rowHeight)
                                        .fillMaxHeight()
                                        .opens(cell.point, onPoint),
                            )
                        }
                    }
                }
            }
            if (columns.any { it.footer.isNotEmpty() }) {
                HorizontalDivider(Modifier.width(total))
                Row {
                    columns.zip(widths).forEach { (column, width) ->
                        Footer(column, Modifier.width(width))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderCell(
    column: TableColumn,
    modifier: Modifier = Modifier,
) {
    Text(
        text = column.name,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelLargeEmphasized,
        textAlign = column.alignment.toTextAlign(),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(CELL_PADDING),
    )
}

@Composable
private fun Footer(
    column: TableColumn,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = modifier.padding(CELL_PADDING)) {
        column.footer.forEach { value ->
            Text(
                text = value.shownText(),
                color = if (value.text == null) colors.onSurfaceVariant else colors.onSurface,
                style = MaterialTheme.typography.labelLargeEmphasized,
                textAlign = column.alignment.toTextAlign(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun Alignment.toTextAlign() =
    when (this) {
        Alignment.AUTO, Alignment.LEFT -> TextAlign.Start
        Alignment.CENTER -> TextAlign.Center
        Alignment.RIGHT -> TextAlign.End
    }

private fun CellHeight.minimum(): Dp =
    when (this) {
        CellHeight.SMALL -> SMALL_ROW
        CellHeight.MEDIUM -> MEDIUM_ROW
        CellHeight.LARGE -> LARGE_ROW
    }

private val SMALL_ROW = 36.dp
private val MEDIUM_ROW = 42.dp
private val LARGE_ROW = 48.dp

/** The space around the text of a cell. */
internal val CELL_PADDING = 8.dp
