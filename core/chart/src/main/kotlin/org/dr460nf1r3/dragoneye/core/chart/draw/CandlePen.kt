package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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

/** Draws one candle after the other. Each has the width of its [column] without the gap. */
internal class CandlePen(
    private val scope: DrawScope,
    private val frame: PlotFrame,
    column: Float,
    private val style: CandleStyle,
) {
    private val isBars = with(scope) { style.isBars || column < NARROWEST_CANDLE.toPx() }
    private val width = maxOf(a = BODY_SHARE * column, b = 1f)
    private val line =
        with(scope) { minOf(a = (if (width <= NARROW_BODY.toPx()) THIN_LINE else LINE).toPx(), b = width) }

    // The edge has the full colour, because the area itself has too little contrast for a value.
    fun drawVolume(
        candle: Candle,
        scale: ValueScale,
    ) {
        val top = frame.yOf(candle.volume ?: return, scale)
        if (top.isNaN()) return
        val bar = Rect(left = left(candle), top = top, right = left(candle) + width, bottom = frame.startOf(0.0, scale))
        val color = style.colors.getValue(candle.direction)
        scope.drawRect(color = color, topLeft = bar.topLeft, size = bar.size, alpha = style.volumeOpacity)
        scope.drawRect(color = color, topLeft = bar.topLeft, size = Size(width = width, height = line))
    }

    fun drawPrice(
        candle: Candle,
        scale: ValueScale,
    ) {
        val price = candle.price ?: return
        val color = style.colors.getValue(candle.direction)
        val (open, close) = listOf(price.open, price.close).map { frame.yOf(it, scale) }
        if (open.isNaN() || close.isNaN()) return
        val high = frame.yOf(price.high, scale)
        val low = frame.yOf(price.low, scale)
        val x = frame.xOf(candle.time)
        if (isBars) {
            drawStick(x = x, from = high, to = low, color = color)
            drawTick(from = left(candle), y = open, color = color)
            drawTick(from = x, y = close, color = color)
        } else {
            val body =
                Rect(
                    left = left(candle),
                    top = minOf(a = open, b = close),
                    right = left(candle) + width,
                    bottom = maxOf(a = open, b = close),
                )
            drawStick(x = x, from = high, to = body.top, color = color)
            drawStick(x = x, from = body.bottom, to = low, color = color)
            drawBody(body, isFilled = price.isFalling, color = color)
        }
    }

    private fun left(candle: Candle): Float = frame.xOf(candle.time) - width / 2

    private fun drawStick(
        x: Float,
        from: Float,
        to: Float,
        color: Color,
    ) {
        if (to > from) {
            scope
                .drawRect(
                    color = color,
                    topLeft = Offset(x = x - line / 2, y = from),
                    size = Size(width = line, height = to - from),
                )
        }
    }

    private fun drawTick(
        from: Float,
        y: Float,
        color: Color,
    ) {
        scope
            .drawRect(
                color = color,
                topLeft = Offset(x = from, y = y - line / 2),
                size = Size(width = width / 2, height = line),
            )
    }

    private fun drawBody(
        body: Rect,
        isFilled: Boolean,
        color: Color,
    ) {
        if (isFilled || body.height <= line * 2) {
            val height = maxOf(a = body.height, b = line)
            scope.drawRect(color = color, topLeft = body.topLeft, size = Size(width = width, height = height))
        } else {
            val inner = body.deflate(line / 2)
            scope.drawRect(color = color, topLeft = inner.topLeft, size = inner.size, style = Stroke(line))
        }
    }
}
