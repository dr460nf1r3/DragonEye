package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.HeatmapModel
import org.dr460nf1r3.dragoneye.core.chart.draw.PlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.areaAt
import org.dr460nf1r3.dragoneye.core.chart.draw.drawBucketMark
import org.dr460nf1r3.dragoneye.core.chart.draw.drawHeatmapAxes
import org.dr460nf1r3.dragoneye.core.chart.draw.drawHeatmapCells
import org.dr460nf1r3.dragoneye.core.chart.draw.heatmapLayout
import org.dr460nf1r3.dragoneye.core.chart.draw.heatmapRaster
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import kotlin.math.roundToInt

/** The cells of a heatmap in the [window]. The [place] is the one of the cursor on the vertical axis. */
@Composable
internal fun HeatmapPlot(
    model: HeatmapModel,
    content: HeatmapContent,
    palette: StableList<Color>,
    window: LongRange,
    labels: PlaceLabels,
    modifier: Modifier = Modifier,
    cursor: () -> Long? = { null },
    place: () -> Float? = { null },
    input: @Composable (PlotFrame) -> Modifier = { Modifier },
) {
    val text = rememberPlotText()
    val colors = rememberChartColors()
    PlotBox(modifier) { size ->
        val layout =
            remember(model, window, size, text) {
                heatmapLayout(
                    scale = model.scale,
                    placement = content.axis.placement,
                    window = window,
                    size = size,
                    text = text,
                    labels = labels,
                )
            }
        val gap = text.pixels(content.cellGap.dp)
        val height =
            layout.frame.area.height
                .roundToInt()
        val raster =
            remember(model, palette, height, gap) {
                heatmapRaster(model = model, palette = palette, height = height, gap = gap)
            }
        Canvas(Modifier.fillMaxSize().then(input(layout.frame))) {
            drawHeatmapAxes(layout, colors)
            drawHeatmapCells(model = model, raster = raster, frame = layout.frame, gap = gap)
            cursor()?.let { model.areaAt(it, place(), layout.frame) }?.let { drawBucketMark(it, colors) }
        }
    }
}
