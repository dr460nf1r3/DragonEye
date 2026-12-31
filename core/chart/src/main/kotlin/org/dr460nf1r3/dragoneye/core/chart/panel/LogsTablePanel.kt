package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.PanelTouch
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.RefusedExpressions
import org.dr460nf1r3.dragoneye.core.chart.data.TableChoices
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.logview.LogLineSheet
import org.dr460nf1r3.dragoneye.core.logview.rememberOpenLine
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import java.time.ZoneId

/** A row opens the detail of its line, or else its values as in each other table. */
@Composable
internal fun LogsTablePanel(
    panel: Panel,
    content: LogsTableContent,
    data: PanelData,
    refused: RefusedExpressions,
    region: Region,
    touch: PanelTouch?,
    modifier: Modifier = Modifier,
) {
    Calculated(
        panel,
        SameObject(data),
        region,
        calculate = { logRowsOf(panel = panel, content = content, data = data, refused = refused, region = region) },
        modifier = modifier,
    ) { rows ->
        val choices = touch?.table?.choices ?: TableChoices()
        Calculated(rows, choices, calculate = { shownLines(rows, choices) }) { shown ->
            LogsTablePanel(rows = rows, shown = shown, content = content, zone = region.zone, touch = touch)
        }
    }
}

@Composable
private fun LogsTablePanel(
    rows: LogRows,
    shown: ShownLines,
    content: LogsTableContent,
    zone: ZoneId,
    touch: PanelTouch?,
    modifier: Modifier = Modifier,
) {
    val view = remember(touch) { TableView(window = null, touch = touch) { StableList(emptyList()) } }
    val line = rememberOpenLine(remember(shown) { StableList(shown.readable) })
    var row by remember { mutableStateOf<TableRow?>(null) }
    if (rows.isEmpty) {
        PanelMessage(stringResource(R.string.chart_no_lines), modifier)
    } else {
        val open = { opened: TableRow ->
            val opening = shown.lineOf(opened)
            if (!content.hasDetails) {
                row = opened
            } else if (opening != null) {
                line.show(opening)
            }
        }
        ChosenTable(
            control = touch?.table,
            fields = rows.fields,
            isWithoutMatch = shown.table.isWithoutMatch,
            modifier = modifier,
        ) { inner ->
            CellTable(
                columns = shown.table.columns,
                content = content.table,
                window = view.window,
                onOpen = open.takeIf { touch != null },
                onSort = touch?.table?.let { it::sortBy },
                modifier = inner,
            )
        }
    }
    line.line?.let {
        LogLineSheet(line = it, zone = zone, onDismiss = line::close, onShowSurrounding = touch?.onShowSurrounding)
    }
    row?.let { opened ->
        ChoiceSheet(onDismiss = { row = null }) { onClose ->
            RowDetails(row = opened, content = content.table, view = view, onClose = onClose)
        }
    }
}
