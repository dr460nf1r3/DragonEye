package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Stroke
import org.dr460nf1r3.dragoneye.core.chart.data.Candle
import org.dr460nf1r3.dragoneye.core.chart.data.Candle.Direction
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.toXyStyle
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.chart.math.LinearScale
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PointStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.PointStyle.Shape
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.util.IdentityHashMap

private val AREA = Rect(left = 0f, top = 0f, right = 100f, bottom = 100f)
private const val ELEMENTS = 100

/** A chart with thousands of elements stops if the drawing makes an object for each of them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StrokesTest {
    private val frame = PlotFrame(AREA, window = 0L..100L)

    @Test
    fun `all points of a series have the same stroke`() {
        val mark = XyMark(center = Offset(x = 50f, y = 50f), radius = 4f, color = ChartColor.Slot(0))
        val series =
            Shape.entries.map { shape ->
                val style = FieldOptions(points = PointStyle(shape = shape)).toXyStyle()
                XyMarks(style = style, color = mark.color, points = List(ELEMENTS) { mark }, line = Path())
            }

        val strokes = usedAndDifferentStrokes { series.forEach { drawMarks(it, mapOf(mark.color to Color.Black)) } }
        assertEquals(series.size * ELEMENTS to series.size, strokes)
    }

    @Test
    fun `all bars of a series have the same stroke`() {
        val bars = List(ELEMENTS) { Rect(left = it.toFloat(), top = 10f, right = it + 8f, bottom = 90f) }

        assertEquals(ELEMENTS to 1, usedAndDifferentStrokes { drawBars(bars, Color.Black, opacity = 0.5f) })
    }

    @Test
    fun `all candles have the same stroke`() {
        val price = Candle.Price(open = 2.0, high = 9.0, low = 1.0, close = 8.0)
        val candle = Candle(time = 50, price = price, volume = 5.0, direction = Direction.UP)
        val style = CandleStyle(isBars = false, volumeOpacity = 1f, colors = mapOf(Direction.UP to Color.Black))
        val scale = LinearScale(Bounds(min = 0.0, max = 10.0))

        val strokes =
            usedAndDifferentStrokes {
                val pen = CandlePen(scope = this, frame = frame, column = 40f, style = style)
                repeat(ELEMENTS) { pen.drawPrice(candle, scale) }
            }
        assertEquals(ELEMENTS to 1, strokes)
    }

    private fun usedAndDifferentStrokes(draw: DrawScope.() -> Unit): Pair<Int, Int> {
        val used = mutableListOf<Stroke>()
        DrawnShapes.drawn(AREA.size) { StrokeWatch(this, used).draw() }
        val different = IdentityHashMap<Stroke, Unit>().apply { used.forEach { put(it, Unit) } }
        return used.size to different.size
    }

    private class StrokeWatch(
        scope: DrawScope,
        private val used: MutableList<Stroke>,
    ) : DrawScope by scope {
        override fun drawRect(
            color: Color,
            topLeft: Offset,
            size: Size,
            alpha: Float,
            style: DrawStyle,
            colorFilter: ColorFilter?,
            blendMode: BlendMode,
        ) {
            (style as? Stroke)?.let(used::add)
        }

        override fun drawCircle(
            color: Color,
            radius: Float,
            center: Offset,
            alpha: Float,
            style: DrawStyle,
            colorFilter: ColorFilter?,
            blendMode: BlendMode,
        ) {
            (style as? Stroke)?.let(used::add)
        }

        override fun drawRoundRect(
            color: Color,
            topLeft: Offset,
            size: Size,
            cornerRadius: CornerRadius,
            style: DrawStyle,
            alpha: Float,
            colorFilter: ColorFilter?,
            blendMode: BlendMode,
        ) {
            (style as? Stroke)?.let(used::add)
        }
    }
}
