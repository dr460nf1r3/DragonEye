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
import org.dr460nf1r3.dragoneye.core.chart.draw.drawGrid
import org.dr460nf1r3.dragoneye.core.chart.draw.drawLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.drawThresholds
import org.dr460nf1r3.dragoneye.core.chart.draw.plotLayout
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

private const val CACHED_LABELS = 64

/** The plot with its axes. The [input] gets the place of the plot, because it turns a touch into a time. */
@Composable
internal fun TimeSeriesPlot(
    model: TimeSeriesModel,
    labels: PlaceLabels,
    modifier: Modifier = Modifier,
    cursor: () -> Long? = { null },
    marks: PlotMarks = PlotMarks.NONE,
    input: @Composable (PlotFrame) -> Modifier = { Modifier },
) {
    SeriesPlot(
        inputs = StableList(listOf(model, labels, marks)),
        layoutOf = { size, text ->
            val layout = plotLayout(model = model, size = size, labels = labels, text = text)
            layout.copy(marks = marks.drawingIn(layout, text))
        },
        modifier = modifier,
        input = input,
        draw = { layout, colors ->
            drawGrid(layout, colors)
            drawThresholds(layout, colors)
            layout.marks(this)
            drawAllSeries(layout, colors)
            drawLabels(layout, colors)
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
