package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import org.dr460nf1r3.dragoneye.core.chart.data.ChartSeries
import org.dr460nf1r3.dragoneye.core.chart.data.SeenCandles
import org.dr460nf1r3.dragoneye.core.chart.math.ValueScale

/** Ported from drawMarkers in public/app/plugins/panel/candlestick/utils.ts of Grafana 13.4.0 (AGPL-3.0-only). */
internal fun DrawScope.drawCandles(
    seen: SeenCandles,
    layout: PlotLayout,
    style: CandleStyle,
) {
    val frame = layout.frame
    val price = layout.scaleOf(seen.price)
    val volume = layout.scaleOf(seen.volume)
    val column = seen.step?.let { frame.xOf(frame.window.first + it) - frame.area.left } ?: frame.area.width
    val pen = CandlePen(scope = this, frame = frame, column = column, style = style)
    clipRect(left = frame.area.left, top = frame.area.top, right = frame.area.right, bottom = frame.area.bottom) {
        seen.candles.forEach { candle ->
            volume?.let { pen.drawVolume(candle, it) }
            price?.let { pen.drawPrice(candle, it) }
        }
    }
}

private fun PlotLayout.scaleOf(series: ChartSeries?): ValueScale? =
    axes.firstOrNull { it.axis.key == series?.axis }?.run { values.scale }
