package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.tableColumns
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.ui.layout.ScrollingChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** Shows one frame at a time, as Grafana does. The names of the frames are above the table if there are more. */
@Composable
internal fun TablePanel(
    fields: StableList<PanelField>,
    content: PanelContent.Table,
    onPoint: ((DataPoint) -> Unit)?,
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
        if (columns.all { it.cells.isEmpty() }) {
            PanelMessage(stringResource(R.string.chart_no_data), Modifier.weight(1f))
        } else {
            CellTable(columns = columns, content = content, onPoint = onPoint, modifier = Modifier.weight(1f))
        }
    }
}
