package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.Candle
import org.dr460nf1r3.dragoneye.core.chart.math.ValueScale

private const val BODY_SHARE = 0.6f

// The body of a narrower candle has no space for an outline.
private val NARROWEST_CANDLE = 4.dp
private val NARROW_BODY = 12.dp
private val LINE = 2.dp
private val THIN_LINE = 1.dp

/**
 * Draws one candle after the other. Each has the width of its [column] without the gap.
 * Ported from drawMarkers in public/app/plugins/panel/candlestick/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class CandlePen(
    private val frame: PlotFrame,
    column: Float,
    private val style: CandleStyle,
    text: PlotText,
) {
    private val isBars = style.isBars || column < text.pixels(NARROWEST_CANDLE)
    private val width = maxOf(a = BODY_SHARE * column, b = 1f)
    private val line =
        minOf(a = text.pixels(if (width <= text.pixels(NARROW_BODY)) THIN_LINE else LINE), b = width)
    private val outline = Stroke(line)

    fun DrawScope.drawCandles(
        candles: List<Candle>,
        price: ValueScale?,
        volume: ValueScale?,
    ) = candles.forEach { candle ->
        volume?.let { drawVolume(candle, it) }
        price?.let { drawPrice(candle, it) }
    }

    // The edge has the full colour, because the area itself has too little contrast for a value.
    fun DrawScope.drawVolume(
        candle: Candle,
        scale: ValueScale,
    ) {
        val top = frame.yOf(candle.volume ?: return, scale)
        if (top.isNaN()) return
        val corner = Offset(x = left(candle), y = top)
        val size = Size(width = width, height = frame.startOf(0.0, scale) - top)
        val color = style.colors.getValue(candle.direction)
        drawRect(color = color, topLeft = corner, size = size, alpha = style.volumeOpacity)
        drawRect(color = color, topLeft = corner, size = size.copy(height = line))
    }

    fun DrawScope.drawPrice(
        candle: Candle,
        scale: ValueScale,
    ) {
        val price = candle.price ?: return
        val color = style.colors.getValue(candle.direction)
        val open = frame.yOf(price.open, scale)
        val close = frame.yOf(price.close, scale)
        if (open.isNaN() || close.isNaN()) return
        val high = frame.yOf(price.high, scale)
        val low = frame.yOf(price.low, scale)
        val x = frame.xOf(candle.time)
        if (isBars) {
            drawStick(x = x, from = high, to = low, color = color)
            drawTick(from = left(candle), y = open, color = color)
            drawTick(from = x, y = close, color = color)
        } else {
            val top = minOf(a = open, b = close)
            val bottom = maxOf(a = open, b = close)
            drawStick(x = x, from = high, to = top, color = color)
            drawStick(x = x, from = bottom, to = low, color = color)
            drawBody(
                corner = Offset(x = left(candle), y = top),
                height = bottom - top,
                isFilled = price.isFalling,
                color = color,
            )
        }
    }

    private fun left(candle: Candle): Float = frame.xOf(candle.time) - width / 2

    private fun DrawScope.drawStick(
        x: Float,
        from: Float,
        to: Float,
        color: Color,
    ) {
        if (to > from) {
            drawRect(
                color = color,
                topLeft = Offset(x = x - line / 2, y = from),
                size = Size(width = line, height = to - from),
            )
        }
    }

    private fun DrawScope.drawTick(
        from: Float,
        y: Float,
        color: Color,
    ) {
        drawRect(
            color = color,
            topLeft = Offset(x = from, y = y - line / 2),
            size = Size(width = width / 2, height = line),
        )
    }

    private fun DrawScope.drawBody(
        corner: Offset,
        height: Float,
        isFilled: Boolean,
        color: Color,
    ) {
        if (isFilled || height <= line * 2) {
            val size = Size(width = width, height = maxOf(a = height, b = line))
            drawRect(color = color, topLeft = corner, size = size)
        } else {
            val inner = corner + Offset(x = line / 2, y = line / 2)
            val size = Size(width = width - line, height = height - line)
            drawRect(color = color, topLeft = inner, size = size, style = outline)
        }
    }
}
