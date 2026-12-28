package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartModel
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.VerticalBarLayout
import org.dr460nf1r3.dragoneye.core.chart.draw.drawBars
import org.dr460nf1r3.dragoneye.core.chart.draw.drawGrid
import org.dr460nf1r3.dragoneye.core.chart.draw.drawLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.drawPlaceTitle
import org.dr460nf1r3.dragoneye.core.chart.draw.drawThresholds
import org.dr460nf1r3.dragoneye.core.chart.draw.painted
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent

// The text and the outlines of a bar take longer than a value.
private const val VALUES_OF_BAR = 10

/**
 * The categories in the [window], with bars that go up. The background of the one at the [cursor] is marked. It has a
 * layer of its own, so that the bars are not drawn again while a finger moves.
 */
@Composable
internal fun VerticalBars(
    model: BarChartModel,
    content: BarChartContent,
    window: LongRange,
    cursor: () -> Long?,
    modifier: Modifier = Modifier,
    input: @Composable (PlotFrame) -> Modifier = { Modifier },
) {
    PlotBox(modifier) { size, text, colors ->
        val layout = remember(model, size, text) { VerticalBarLayout(model, size, text) }
        val radius = content.radius.toFloat()
        Calculated(
            values = model.places.indicesIn(window).count() * model.series.size * VALUES_OF_BAR,
            layout,
            window,
            content,
            colors,
            calculate = {
                val marks = layout.marks(window, content)
                layout.plot(window, content) to
                    marks.map { it.painted(radius = radius, isHorizontal = false, text = text, colors = colors) }
            },
        ) { (plot, bars) ->
            Canvas(Modifier.fillMaxSize().graphicsLayer {}) {
                cursor()?.let { drawCategory(place = it, model = model, frame = plot.frame, color = colors.track) }
            }
            Canvas(Modifier.fillMaxSize().then(input(plot.frame))) {
                drawGrid(plot, colors)
                drawThresholds(plot, colors)
                clipToPlot(plot.frame) { drawBars(bars) }
                drawLabels(plot, colors)
                layout.title?.let { drawPlaceTitle(it, plot.frame, colors) }
            }
        }
    }
}

private fun DrawScope.drawCategory(
    place: Long,
    model: BarChartModel,
    frame: PlotFrame,
    color: Color,
) {
    val half = model.places.width / 2
    val left = frame.xOf(place - half)
    clipToPlot(frame) {
        drawRect(
            color = color,
            topLeft = Offset(x = left, y = frame.area.top),
            size = Size(width = frame.xOf(place + half) - left, height = frame.area.height),
        )
    }
}

// A part of a category can be beside the plot while the chart moves.
private fun DrawScope.clipToPlot(
    frame: PlotFrame,
    draw: DrawScope.() -> Unit,
) {
    clipRect(left = frame.area.left, top = 0f, right = frame.area.right, bottom = frame.area.bottom, block = draw)
}
