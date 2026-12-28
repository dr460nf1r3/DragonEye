package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.dr460nf1r3.dragoneye.core.chart.data.HeatmapModel
import org.dr460nf1r3.dragoneye.core.chart.draw.PlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.areaAt
import org.dr460nf1r3.dragoneye.core.chart.draw.drawBucketMark
import org.dr460nf1r3.dragoneye.core.chart.draw.drawHeatmapAxes
import org.dr460nf1r3.dragoneye.core.chart.draw.drawHeatmapCells
import org.dr460nf1r3.dragoneye.core.chart.draw.heatmapLayout
import org.dr460nf1r3.dragoneye.core.chart.draw.heatmapRaster
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import kotlin.math.roundToInt

/** The columns of the [raster] are those of its [model], which can be the one before the model on the screen. */
@Immutable
private data class HeatmapImage(
    val model: HeatmapModel,
    val raster: ImageBitmap,
)

/**
 * The cells of a heatmap in the [window]. The [place] is the one of the cursor on the vertical axis.
 *
 * The [otherThread] always fills the image, because its size is that of the plot and not that of the data. Only a
 * preview does not wait for it, because it has a single picture.
 */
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
    otherThread: CoroutineDispatcher = Dispatchers.Default,
    input: @Composable (PlotFrame) -> Modifier = { Modifier },
) {
    PlotBox(modifier) { size, text, colors ->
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
        val image =
            rememberCalculated(
                if (LocalInspectionMode.current) 0 else Int.MAX_VALUE,
                model,
                palette,
                height,
                gap,
                dispatcher = otherThread,
            ) {
                HeatmapImage(model, heatmapRaster(model = model, palette = palette, height = height, gap = gap))
            }
        Canvas(Modifier.fillMaxSize().then(input(layout.frame))) {
            drawHeatmapAxes(layout, colors)
            image?.let { drawHeatmapCells(model = it.model, raster = it.raster, frame = layout.frame, gap = gap) }
            cursor()?.let { model.areaAt(it, place(), layout.frame) }?.let { drawBucketMark(it, colors) }
        }
        if (image == null) CalculatingChart()
    }
}
