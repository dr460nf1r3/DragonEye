package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.draw.TimePlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.event.EventMarks
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.ui.share.isInPicture
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

private const val LEGEND_ITEMS = 6
private const val LEGEND_ROWS = 3

@Composable
internal fun TimeSeriesPanel(
    model: TimeSeriesModel,
    legend: StableList<LegendItem>,
    content: PanelContent.TimeSeries,
    region: Region,
    marks: EventMarks?,
    modifier: Modifier = Modifier,
) {
    ChartWithLegend(isEmpty = model.series.isEmpty(), modifier = modifier) {
        TimeSeriesPlot(
            model = model,
            labels = TimePlaceLabels(region),
            modifier = Modifier.fillMaxWidth().weight(1f),
            events = marks,
        )
        ItemLegend(legend, content.legend)
    }
}

/** The legend that the dashboard wants, or none. A picture needs one in each case, because nobody can touch a line. */
@Composable
internal fun ItemLegend(
    items: StableList<LegendItem>,
    legend: LegendOptions,
    modifier: Modifier = Modifier,
) {
    val isPartOfPicture = isInPicture && items.isNotEmpty()
    if (legend.isVisible || isPartOfPicture) {
        if (legend.isTable) LegendTable(items, LEGEND_ROWS, modifier) else CompactLegend(items, LEGEND_ITEMS, modifier)
    }
}
