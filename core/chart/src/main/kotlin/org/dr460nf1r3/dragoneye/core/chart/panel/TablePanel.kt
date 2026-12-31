package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.ShownTable
import org.dr460nf1r3.dragoneye.core.chart.data.TableChoices
import org.dr460nf1r3.dragoneye.core.chart.data.shownTable
import org.dr460nf1r3.dragoneye.core.chart.rememberTableControl
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.ui.label.ChoiceChip
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.ScrollingChipRow
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** Shows one frame at a time, as Grafana does. The names of the frames are above the table if there are more. */
@Composable
internal fun TablePanel(
    fields: StableList<PanelField>,
    content: PanelContent.Table,
    view: TableView,
    modifier: Modifier = Modifier,
) {
    val frames = remember(fields) { fields.map { it.frame }.distinctBy(System::identityHashCode) }
    val chosen = view.touch?.table
    val control = chosen ?: rememberTableControl()
    val frame = frames.getOrNull(control.frame) ?: frames.firstOrNull()
    val own = remember(fields, frame?.let(::SameObject)) { StableList(fields.filter { it.frame === frame }) }
    val table = rememberShown(own, content, control.choices)
    var open by remember { mutableStateOf<TableRow?>(null) }
    Column(modifier = modifier) {
        if (frames.size > 1) {
            ScrollingChipRow(contentPadding = PaddingValues(bottom = MaterialTheme.spacing.itemGap)) {
                itemsIndexed(frames) { index, choice ->
                    ChoiceChip(
                        text = choice.name ?: choice.refId,
                        isChosen = choice === frame,
                        onClick = { control.showFrame(index) },
                    )
                }
            }
        }
        if (table == null) {
            CalculatingPanel(Modifier.weight(1f))
        } else {
            ChosenTable(
                control = chosen,
                fields = own,
                isWithoutMatch = table.isWithoutMatch,
                modifier = Modifier.weight(1f, fill = false),
            ) { inner ->
                if (table.columns.all { it.cells.isEmpty() }) {
                    PanelMessage(stringResource(R.string.chart_no_data), inner)
                } else {
                    val openRow = { row: TableRow -> open = row }
                    CellTable(
                        columns = table.columns,
                        content = content,
                        window = view.window,
                        onOpen = openRow.takeIf { view.touch != null },
                        onSort = chosen?.let { it::sortBy },
                        modifier = inner,
                    )
                }
            }
        }
    }
    open?.let { row ->
        ChoiceSheet(onDismiss = { open = null }) { onClose ->
            RowDetails(row = row, content = content, view = view, onClose = onClose)
        }
    }
}

// The sort, the filters and the footers read whole columns.
@Composable
private fun rememberShown(
    fields: StableList<PanelField>,
    content: PanelContent.Table,
    choices: TableChoices,
): ShownTable? = rememberCalculated(fields, content, choices) { shownTable(fields, content.sort, choices) }
