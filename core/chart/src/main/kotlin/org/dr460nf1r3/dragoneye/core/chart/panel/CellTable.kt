package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Alignment
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.CellHeight
import org.dr460nf1r3.dragoneye.core.ui.layout.InnerList
import org.dr460nf1r3.dragoneye.core.ui.share.PictureNeedsAll
import org.dr460nf1r3.dragoneye.core.ui.share.isInPicture
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

/** All columns have the same height in a row, and the table scrolls and fades if they do not fit. */
@Composable
internal fun CellTable(
    columns: StableList<TableColumn>,
    content: PanelContent.Table,
    window: LongRange?,
    onOpen: ((TableRow) -> Unit)?,
    modifier: Modifier = Modifier,
    onSort: ((String) -> Unit)? = null,
) {
    val isScreen = !isInPicture
    BoxWithConstraints(modifier) {
        val scroll = rememberScrollState()
        val layout = rememberTableLayout(columns, scroll, maxWidth)
        if (layout == null) {
            CalculatingPanel()
        } else {
            CellRows(
                layout = layout,
                scroll = scroll,
                content = content,
                window = window,
                onOpen = onOpen.takeIf { isScreen },
                onSort = onSort.takeIf { isScreen },
            )
        }
    }
}

@Composable
private fun CellRows(
    layout: TableLayout,
    scroll: ScrollState,
    content: PanelContent.Table,
    window: LongRange?,
    onOpen: ((TableRow) -> Unit)?,
    onSort: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val rows = rememberRowsState(layout)
    PictureNeedsAll(rows)
    val rowHeight = content.cellHeight.minimum().coerceAtLeast(if (onOpen == null) 0.dp else TOUCH_SIZE)
    Column(modifier.endFade(scroll, Orientation.Horizontal).horizontalScroll(scroll)) {
        if (content.hasHeader) {
            ColumnRow(layout) { column, width -> HeaderCell(column, onSort, Modifier.width(width.total)) }
            HorizontalDivider(Modifier.width(layout.total))
        }
        InnerList(Modifier.weight(1f, fill = false), rows) {
            items(layout.columns.maxOf { it.cells.size }) { index ->
                val row = remember(layout.columns, index) { TableRow(layout.columns, index) }
                ColumnRow(
                    layout = layout,
                    modifier =
                        Modifier
                            .height(IntrinsicSize.Min)
                            .heightIn(min = rowHeight)
                            .tableRow(rowText(row), onOpen?.let { { it(row) } }),
                ) { column, width ->
                    Cell(
                        cell = row.cellOf(column),
                        column = column,
                        valueWidth = width.value,
                        window = window,
                        modifier = Modifier.width(width.total).heightIn(min = rowHeight).fillMaxHeight(),
                    )
                }
            }
        }
        if (layout.columns.any { it.footer.isNotEmpty() }) {
            HorizontalDivider(Modifier.width(layout.total))
            ColumnRow(layout) { column, width -> Footer(column, Modifier.width(width.total)) }
        }
    }
}

// A screen reader says the row at once, because a value has no meaning without the name of its column.
@Composable
private fun Modifier.tableRow(
    text: String,
    onOpen: (() -> Unit)?,
): Modifier {
    val label = stringResource(R.string.chart_open_row)
    val said = semantics(mergeDescendants = true) { contentDescription = text }
    return if (onOpen == null) said else said.clickable(onClickLabel = label, onClick = onOpen)
}

@Composable
private fun rowText(row: TableRow): String {
    val named = row.columns.filterNot { it.hasTables }
    val values =
        named.take(SPOKEN_VALUES).map { column ->
            val cell = row.cellOf(column)
            val value = column.shownText(cell).ifEmpty { stringResource(R.string.chart_no_data) }
            stringResource(R.string.chart_series_value, column.title, value.withState(cell.color))
        }
    val more = named.size - values.size
    val end = if (more > 0) listOf(pluralStringResource(R.plurals.chart_more, count = more, more)) else emptyList()
    return (values + end).joinToString()
}

// Another order starts at its first row. A refresh and a rotation keep the place.
@Composable
private fun rememberRowsState(layout: TableLayout): LazyListState {
    val sorting = layout.columns.map { it.sorting }
    return rememberSaveable(sorting, saver = LazyListState.Saver) { LazyListState() }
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
                textAlign = column.footerAlignment.toTextAlign(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

internal fun Alignment.toTextAlign() =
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

// Nobody listens to a hundred values.
private const val SPOKEN_VALUES = 10
private val SMALL_ROW = 36.dp
private val MEDIUM_ROW = 42.dp
private val LARGE_ROW = 48.dp

/** The space around the text of a cell. */
internal val CELL_PADDING = 8.dp
