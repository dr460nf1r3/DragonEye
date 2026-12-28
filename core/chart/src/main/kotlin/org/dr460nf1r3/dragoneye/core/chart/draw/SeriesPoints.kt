package org.dr460nf1r3.dragoneye.core.chart.draw

import org.dr460nf1r3.dragoneye.core.chart.data.ChartSeries
import org.dr460nf1r3.dragoneye.core.chart.math.PlotPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Drawing
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Points

/**
 * A sample without a neighbour has no line, so it always has a point.
 * Ported from packages/grafana-ui/src/components/uPlot/config/UPlotSeriesBuilder.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun pointsOf(
    series: ChartSeries,
    runs: List<List<PlotPoint>>,
    isCrowded: Boolean,
): List<PlotPoint> {
    val style = series.style
    val isAutomatic = style.points == Points.AUTO && style.drawing == Drawing.LINE
    return when {
        style.drawing == Drawing.POINTS || style.points == Points.ALWAYS -> runs.flatten()
        isAutomatic && isCrowded -> runs.filter { it.size == 1 }.flatten()
        isAutomatic -> runs.flatten()
        else -> emptyList()
    }
}
