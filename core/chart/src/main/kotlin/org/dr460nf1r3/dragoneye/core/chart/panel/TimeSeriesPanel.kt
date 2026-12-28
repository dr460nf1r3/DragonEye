package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.draw.TimePlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

@Composable
internal fun TimeSeriesPanel(
    model: TimeSeriesModel,
    content: PanelContent.TimeSeries,
    region: Region,
    modifier: Modifier = Modifier,
) {
    ChartWithLegend(isEmpty = model.series.isEmpty(), modifier = modifier) {
        TimeSeriesPlot(model, TimePlaceLabels(region), Modifier.fillMaxWidth().weight(1f))
        PanelLegend(legendItems(model.series, content.legend.calculations), content.legend)
    }
}
