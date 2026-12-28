package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartModel
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.VerticalBarLayout
import org.dr460nf1r3.dragoneye.core.chart.draw.drawBars
import org.dr460nf1r3.dragoneye.core.chart.draw.drawGrid
import org.dr460nf1r3.dragoneye.core.chart.draw.drawLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.drawThresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent

/** The categories in the [window], with bars that go up. The background of the one at the [cursor] is marked. */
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
        val plot = remember(layout, window, content) { layout.plot(window, content) }
        val marks = remember(layout, window, content) { layout.marks(window, content) }
        Canvas(Modifier.fillMaxSize().then(input(plot.frame))) {
            clipToPlot(plot.frame) {
                cursor()?.let { place ->
                    val half = model.places.width / 2
                    val left = plot.frame.xOf(place - half)
                    drawRect(
                        color = colors.track,
                        topLeft = Offset(x = left, y = plot.frame.area.top),
                        size = Size(width = plot.frame.xOf(place + half) - left, height = plot.frame.area.height),
                    )
                }
            }
            drawGrid(plot, colors)
            drawThresholds(plot, colors)
            clipToPlot(plot.frame) {
                drawBars(marks = marks, radius = content.radius.toFloat(), isHorizontal = false, colors = colors)
            }
            drawLabels(plot, colors)
        }
    }
}

// A part of a category can be beside the plot while the chart moves.
private fun DrawScope.clipToPlot(
    frame: PlotFrame,
    draw: DrawScope.() -> Unit,
) {
    clipRect(left = frame.area.left, top = 0f, right = frame.area.right, bottom = frame.area.bottom, block = draw)
}
