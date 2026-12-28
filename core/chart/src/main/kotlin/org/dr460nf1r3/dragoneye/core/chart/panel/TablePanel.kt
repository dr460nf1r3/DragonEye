package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn
import org.dr460nf1r3.dragoneye.core.chart.data.tableColumns
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.ScrollingChipRow
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val LARGE_TABLE = 10_000

/** Shows one frame at a time, as Grafana does. The names of the frames are above the table if there are more. */
@Composable
internal fun TablePanel(
    fields: StableList<PanelField>,
    content: PanelContent.Table,
    view: TableView,
    modifier: Modifier = Modifier,
) {
    val frames = remember(fields) { fields.map { it.frame }.distinctBy(System::identityHashCode) }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val frame = frames.getOrNull(selected) ?: frames.firstOrNull()
    val columns = rememberColumns(fields, frame, content)
    var open by remember { mutableStateOf<TableRow?>(null) }
    Column(modifier = modifier) {
        if (frames.size > 1) {
            ScrollingChipRow(contentPadding = PaddingValues(bottom = MaterialTheme.spacing.itemGap)) {
                itemsIndexed(frames) { index, choice ->
                    FilterChip(
                        selected = choice === frame,
                        onClick = { selected = index },
                        label = { Text(choice.name ?: choice.refId) },
                    )
                }
            }
        }
        if (columns == null) {
            Box(Modifier.weight(1f))
        } else if (columns.all { it.cells.isEmpty() }) {
            PanelMessage(stringResource(R.string.chart_no_data), Modifier.weight(1f))
        } else {
            val openRow = { row: Int -> open = TableRow(columns, row) }
            CellTable(
                columns = columns,
                content = content,
                window = view.window,
                onOpen = openRow.takeIf { view.isLarge },
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
    open?.let { row -> ChoiceSheet(onDismiss = { open = null }) { RowDetails(row, content, view) } }
}

// The sort and the footers read whole columns.
@Composable
private fun rememberColumns(
    fields: StableList<PanelField>,
    frame: Frame?,
    content: PanelContent.Table,
): StableList<TableColumn>? =
    rememberCalculated(
        key = Triple(fields, frame, content),
        isLarge = frame != null && frame.fields.sumOf { it.column.size.toLong() } > LARGE_TABLE,
    ) { (all, shown, table) ->
        StableList(shown?.let { tableColumns(all, it, table.sort) }.orEmpty())
    }
