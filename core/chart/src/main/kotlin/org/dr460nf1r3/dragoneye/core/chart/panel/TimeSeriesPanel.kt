package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

private const val LEGEND_ITEMS = 6
private const val LEGEND_ROWS = 3

@Composable
internal fun TimeSeriesPanel(
    model: TimeSeriesModel,
    content: PanelContent.TimeSeries,
    region: Region,
    modifier: Modifier = Modifier,
) {
    if (model.series.isEmpty()) {
        PanelMessage(stringResource(R.string.chart_no_data), modifier)
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
            TimeSeriesPlot(model, region, Modifier.fillMaxWidth().weight(1f))
            if (content.legend.isVisible) {
                val items = legendItems(model.series, content.legend.calculations)
                if (content.legend.isTable) LegendTable(items, LEGEND_ROWS) else CompactLegend(items, LEGEND_ITEMS)
            }
        }
    }
}
