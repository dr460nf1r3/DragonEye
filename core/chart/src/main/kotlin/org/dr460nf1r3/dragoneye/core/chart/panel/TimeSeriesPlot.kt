package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.draw.PlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotMarks
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotText
import org.dr460nf1r3.dragoneye.core.chart.draw.drawAllSeries
import org.dr460nf1r3.dragoneye.core.chart.draw.drawCursor
import org.dr460nf1r3.dragoneye.core.chart.draw.drawEventStrip
import org.dr460nf1r3.dragoneye.core.chart.draw.drawEvents
import org.dr460nf1r3.dragoneye.core.chart.draw.drawGrid
import org.dr460nf1r3.dragoneye.core.chart.draw.drawPlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.drawThresholds
import org.dr460nf1r3.dragoneye.core.chart.draw.drawValueLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.eventScene
import org.dr460nf1r3.dragoneye.core.chart.draw.plotLayout
import org.dr460nf1r3.dragoneye.core.chart.draw.stripHeight
import org.dr460nf1r3.dragoneye.core.chart.event.EventMarks
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

private const val CACHED_LABELS = 64

/**
 * The plot with its axes in the [window], which is newer than the [model] while it moves. The [input] gets the place of
 * the plot, because it turns a touch into a time.
 */
@Composable
internal fun TimeSeriesPlot(
    model: TimeSeriesModel,
    labels: PlaceLabels,
    modifier: Modifier = Modifier,
    window: LongRange = model.window,
    cursor: () -> Long? = { null },
    marks: PlotMarks = PlotMarks.NONE,
    events: EventMarks? = null,
    input: @Composable (PlotFrame) -> Modifier = { Modifier },
) {
    val density = LocalDensity.current
    val eventColors = rememberChartColors()
    SeriesPlot(
        inputs = StableList(listOfNotNull(model, labels, marks, events, eventColors)),
        layoutOf = { size, text ->
            val strip = with(density) { events.stripHeight.toPx() }
            val layout = plotLayout(model = model, size = size, labels = labels, text = text, strip = strip)
            layout.copy(
                marks = marks.drawingIn(layout, text),
                events = events?.let { density.eventScene(it, layout.frame, eventColors) },
            )
        },
        modifier = modifier,
        input = input,
        window = window,
        frame = { layout, colors ->
            drawGrid(layout, colors)
            drawThresholds(layout, colors)
            drawValueLabels(layout, colors)
        },
        data = { layout, colors ->
            layout.events?.let { drawEvents(it, layout.frame.area) }
            layout.marks(this)
            drawAllSeries(layout, colors)
            drawPlaceLabels(layout, colors)
            layout.events?.let { drawEventStrip(it, top = layout.frame.area.bottom, surface = colors.surface) }
            cursor()?.let { drawCursor(time = it, layout = layout, colors = colors) }
        },
    )
}

@Composable
internal fun rememberPlotText(style: TextStyle = MaterialTheme.typography.labelSmall): PlotText {
    val measurer: TextMeasurer = rememberTextMeasurer(CACHED_LABELS)
    val density = LocalDensity.current
    return remember(measurer, style, density) { PlotText(measurer, style, density) }
}
