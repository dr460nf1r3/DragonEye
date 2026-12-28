package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.draw.PlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotLayout
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotText
import org.dr460nf1r3.dragoneye.core.chart.draw.drawAllSeries
import org.dr460nf1r3.dragoneye.core.chart.draw.drawCursor
import org.dr460nf1r3.dragoneye.core.chart.draw.drawGrid
import org.dr460nf1r3.dragoneye.core.chart.draw.drawLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.drawThresholds
import org.dr460nf1r3.dragoneye.core.chart.draw.plotLayout
import org.dr460nf1r3.dragoneye.core.chart.math.valueNear
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors

/** A cursor also shows a value that is a little beside it, as in Grafana. */
internal val CURSOR_DISTANCE = 15.dp

private const val CACHED_LABELS = 64

/** The plot with its axes. The [input] gets the place of the plot, because it turns a touch into a time. */
@Composable
internal fun TimeSeriesPlot(
    model: TimeSeriesModel,
    labels: PlaceLabels,
    modifier: Modifier = Modifier,
    cursor: () -> Long? = { null },
    marks: DrawScope.(PlotLayout) -> Unit = {},
    input: @Composable (PlotFrame) -> Modifier = { Modifier },
) {
    val text = rememberPlotText()
    val colors = rememberChartColors()
    BoxWithConstraints(modifier) {
        val size = Size(width = constraints.maxWidth.toFloat(), height = constraints.maxHeight.toFloat())
        val layout =
            remember(model, size, labels, text) { plotLayout(model = model, size = size, labels = labels, text = text) }
        Canvas(Modifier.fillMaxSize().then(input(layout.frame))) {
            drawGrid(layout, colors)
            drawThresholds(layout, colors)
            marks(layout)
            drawAllSeries(layout, colors)
            drawLabels(layout, colors)
            cursor()?.let { time ->
                val distance = layout.frame.milliseconds(CURSOR_DISTANCE.toPx())
                drawCursor(
                    x = layout.frame.xOf(time),
                    points = pointsAt(time = time, distance = distance, layout = layout, colors = colors),
                    layout = layout,
                    colors = colors,
                )
            }
        }
    }
}

/** A plot that measures its labels on another thread needs one without [cachedLabels]. */
@Composable
internal fun rememberPlotText(cachedLabels: Int = CACHED_LABELS): PlotText {
    val measurer: TextMeasurer = rememberTextMeasurer(cachedLabels)
    val style = MaterialTheme.typography.labelSmall
    val density = LocalDensity.current
    return remember(measurer, style, density) { PlotText(measurer, style, density) }
}

private fun pointsAt(
    time: Long,
    distance: Long,
    layout: PlotLayout,
    colors: ChartColors,
): List<Pair<Offset, Color>> =
    layout.axes.flatMap { axis ->
        axis.axis.drawnSeries.mapNotNull { series ->
            series.extents.valueNear(time, distance)?.takeIf { it.top.isFinite() }?.let { extent ->
                val point = Offset(x = layout.frame.xOf(time), y = layout.frame.yOf(extent.top, axis.values.scale))
                (point to colors.colorOf(series.color)).takeIf {
                    point.y in layout.frame.area.top..layout.frame.area.bottom
                }
            }
        }
    }
