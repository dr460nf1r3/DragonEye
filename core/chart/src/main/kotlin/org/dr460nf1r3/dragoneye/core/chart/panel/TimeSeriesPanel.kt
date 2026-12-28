package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.chart.data.ChartSeries
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.draw.TimePlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

private const val LEGEND_ITEMS = 6
private const val LEGEND_ROWS = 3

@Composable
internal fun TimeSeriesPanel(
    model: TimeSeriesModel,
    legend: StableList<LegendItem>,
    content: PanelContent.TimeSeries,
    region: Region,
    modifier: Modifier = Modifier,
) {
    ChartWithLegend(isEmpty = model.series.isEmpty(), modifier = modifier) {
        TimeSeriesPlot(model, TimePlaceLabels(region), Modifier.fillMaxWidth().weight(1f))
        ItemLegend(legend, content.legend)
    }
}

/** The legend that the dashboard wants for the [series], or none. */
@Composable
internal fun SeriesLegend(
    series: StableList<ChartSeries>,
    legend: LegendOptions,
    modifier: Modifier = Modifier,
) {
    val items =
        rememberCalculated(series.sumOf { it.samples.size }, series, legend) {
            legendItems(series, legend.calculations)
        }
    ItemLegend(items ?: remember(series) { legendItems(series, emptyList()) }, legend, modifier)
}

@Composable
internal fun ItemLegend(
    items: StableList<LegendItem>,
    legend: LegendOptions,
    modifier: Modifier = Modifier,
) {
    if (legend.isVisible) {
        if (legend.isTable) LegendTable(items, LEGEND_ROWS, modifier) else CompactLegend(items, LEGEND_ITEMS, modifier)
    }
}
