package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.graphics.drawscope.DrawScope
import org.dr460nf1r3.dragoneye.core.chart.data.ChartSeries
import org.dr460nf1r3.dragoneye.core.chart.data.SeenCandles
import org.dr460nf1r3.dragoneye.core.chart.math.ValueScale

/**
 * The candles of a panel in their [style].
 * Ported from drawMarkers in public/app/plugins/panel/candlestick/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal data class CandleMarks(
    val seen: SeenCandles,
    val style: CandleStyle,
) : PlotMarks {
    override fun drawingIn(
        layout: PlotLayout,
        text: PlotText,
    ): DrawScope.() -> Unit {
        val frame = layout.frame
        val price = layout.scaleOf(seen.price)
        val volume = layout.scaleOf(seen.volume)
        val column = seen.step?.let { frame.xOf(frame.window.first + it) - frame.area.left } ?: frame.area.width
        val pen = CandlePen(frame = frame, column = column, style = style, text = text)
        return { clipRect(frame.area) { with(pen) { drawCandles(seen.candles, price, volume) } } }
    }

    private fun PlotLayout.scaleOf(series: ChartSeries?): ValueScale? =
        axes.firstOrNull { it.axis.key == series?.axis }?.run { values.scale }
}
