package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.tableColumns
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

/** Shows one frame at a time, as Grafana does. The names of the frames are above the table if there are more. */
@Composable
internal fun TablePanel(
    fields: StableList<PanelField>,
    content: PanelContent.Table,
    modifier: Modifier = Modifier,
) {
    val frames = remember(fields) { fields.map { it.frame }.distinctBy(System::identityHashCode) }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val frame = frames.getOrNull(selected) ?: frames.firstOrNull()
    val columns =
        remember(fields, frame, content) {
            StableList(frame?.let { tableColumns(fields, it, content.sort) }.orEmpty())
        }
    Column(modifier = modifier) {
        if (frames.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                frames.forEachIndexed { index, choice ->
                    FilterChip(
                        selected = choice === frame,
                        onClick = { selected = index },
                        label = { Text(choice.name ?: choice.refId) },
                    )
                }
            }
        }
        if (columns.all { it.cells.isEmpty() }) {
            PanelMessage(stringResource(R.string.chart_no_data), Modifier.weight(1f))
        } else {
            CellTable(columns, content, Modifier.weight(1f))
        }
    }
}
