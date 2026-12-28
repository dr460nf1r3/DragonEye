package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.event.EventMarks
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

private const val LEGEND_ITEMS = 6
private const val LEGEND_ROWS = 3

@Composable
internal fun TimeSeriesPanel(
    model: TimeSeriesModel,
    content: PanelContent.TimeSeries,
    region: Region,
    marks: EventMarks,
    modifier: Modifier = Modifier,
) {
    ChartWithLegend(isEmpty = model.series.isEmpty(), modifier = modifier) {
        TimeSeriesPlot(model = model, region = region, modifier = Modifier.fillMaxWidth().weight(1f), marks = marks)
        if (content.legend.isVisible) {
            val items = legendItems(model.series, content.legend.calculations)
            if (content.legend.isTable) LegendTable(items, LEGEND_ROWS) else CompactLegend(items, LEGEND_ITEMS)
        }
    }
}
