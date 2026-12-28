package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.HeatmapCell
import org.dr460nf1r3.dragoneye.core.chart.data.HeatmapModel
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import kotlin.math.roundToInt

private val HEIGHT = 16.dp
private val SCALE_HEIGHT = 8.dp
private val COUNT_MARK_WIDTH = 3.dp

/** The colours of a heatmap between the lowest and the highest count, with a mark for the cell at the cursor. */
@Composable
internal fun CountLegend(
    model: HeatmapModel,
    palette: StableList<Color>,
    modifier: Modifier = Modifier,
    cell: () -> HeatmapCell? = { null },
) {
    val range = model.range ?: return
    val colors = rememberChartColors()
    LegendRow(modifier) {
        LegendText(model.textOf(range.start))
        Canvas(Modifier.weight(1f).height(HEIGHT)) {
            val sides = List(palette.size + 1) { (it * size.width / palette.size).roundToInt().toFloat() }
            palette.zip(sides.zipWithNext()).forEach { (color, side) ->
                drawRect(
                    color = color,
                    topLeft = Offset(x = side.first, y = (size.height - SCALE_HEIGHT.toPx()) / 2),
                    size = Size(width = side.second - side.first, height = SCALE_HEIGHT.toPx()),
                )
            }
            cell()?.takeIf(model::isShown)?.let { shown ->
                val inset = COUNT_MARK_WIDTH.toPx() / 2
                val x = inset + model.shareOf(shown) * (size.width - 2 * inset)
                drawLine(
                    color = colors.text,
                    start = Offset(x = x, y = inset),
                    end = Offset(x = x, y = size.height - inset),
                    strokeWidth = COUNT_MARK_WIDTH.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
        LegendText(model.textOf(range.endInclusive))
    }
}
