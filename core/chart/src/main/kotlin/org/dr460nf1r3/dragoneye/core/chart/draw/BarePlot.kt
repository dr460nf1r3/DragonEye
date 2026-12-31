package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel

private val MARGIN = 2.dp

/** The plot without labels. It fills the [size] except for a margin, so a line at the edge is not cut. */
internal fun barePlotLayout(
    model: TimeSeriesModel,
    size: Size,
    text: PlotText,
): PlotLayout {
    val margin = text.pixels(MARGIN)
    val area = Rect(Offset.Zero, size).deflate(margin)
    val axes =
        axisLayouts(axes = model.axes, window = model.window, height = area.height, text = text)
            .map { it.copy(ticks = emptyList(), title = null) }
    val layout =
        PlotLayout(
            frame = PlotFrame(area = area, window = model.window),
            axes = axes,
            timeLabels = emptyList(),
            shapes = emptyList(),
        )
    return layout.copy(shapes = layout.seriesShapes(text))
}
