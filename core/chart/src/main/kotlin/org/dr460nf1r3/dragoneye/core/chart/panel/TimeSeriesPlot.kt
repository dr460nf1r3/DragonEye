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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotLayout
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotText
import org.dr460nf1r3.dragoneye.core.chart.draw.drawAllSeries
import org.dr460nf1r3.dragoneye.core.chart.draw.drawCursor
import org.dr460nf1r3.dragoneye.core.chart.draw.drawEventStrip
import org.dr460nf1r3.dragoneye.core.chart.draw.drawEvents
import org.dr460nf1r3.dragoneye.core.chart.draw.drawGrid
import org.dr460nf1r3.dragoneye.core.chart.draw.drawLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.drawThresholds
import org.dr460nf1r3.dragoneye.core.chart.draw.eventStripHeight
import org.dr460nf1r3.dragoneye.core.chart.draw.plotLayout
import org.dr460nf1r3.dragoneye.core.chart.draw.rememberEventScene
import org.dr460nf1r3.dragoneye.core.chart.event.EventMarks
import org.dr460nf1r3.dragoneye.core.chart.format.Region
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
    region: Region,
    modifier: Modifier = Modifier,
    marks: EventMarks = EventMarks(),
    cursor: () -> Long? = { null },
    input: @Composable (PlotFrame) -> Modifier = { Modifier },
) {
    val text = rememberPlotText()
    val colors = rememberChartColors()
    BoxWithConstraints(modifier) {
        val size = Size(width = constraints.maxWidth.toFloat(), height = constraints.maxHeight.toFloat())
        val strip = with(LocalDensity.current) { eventStripHeight(marks.rows) }
        val layout =
            remember(model, size, region, text, strip) {
                plotLayout(model = model, size = size, region = region, text = text, strip = strip)
            }
        val events = rememberEventScene(marks, layout.frame, colors)
        Canvas(Modifier.fillMaxSize().then(input(layout.frame))) {
            drawGrid(layout, colors)
            drawThresholds(layout, colors)
            drawEvents(events, layout.frame.area)
            drawAllSeries(layout, colors)
            drawLabels(layout, colors)
            drawEventStrip(events, top = layout.frame.area.bottom, surface = colors.surface)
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

@Composable
internal fun rememberPlotText(): PlotText {
    val measurer: TextMeasurer = rememberTextMeasurer(CACHED_LABELS)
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
        axis.axis.series.mapNotNull { series ->
            series.extents.valueNear(time, distance)?.takeIf { it.top.isFinite() }?.let { extent ->
                val point = Offset(x = layout.frame.xOf(time), y = layout.frame.yOf(extent.top, axis.values.scale))
                (point to colors.colorOf(series.color)).takeIf {
                    point.y in layout.frame.area.top..layout.frame.area.bottom
                }
            }
        }
    }
