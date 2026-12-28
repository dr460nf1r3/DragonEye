package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions

private const val LEGEND_ITEMS = 6
private const val LEGEND_ROWS = 3

/** The legend as the dashboard wants it, or nothing. */
@Composable
internal fun PanelLegend(
    items: StableList<LegendItem>,
    legend: LegendOptions,
) {
    if (legend.isVisible) {
        if (legend.isTable) LegendTable(items, LEGEND_ROWS) else CompactLegend(items, LEGEND_ITEMS)
    }
}
