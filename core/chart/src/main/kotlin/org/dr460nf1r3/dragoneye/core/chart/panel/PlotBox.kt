package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotText
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.ui.share.PictureNeeds

// A lower plot is hard to read next to a long legend.
private val PICTURE_PLOT = 240.dp

/** The [plot] gets its size in pixels before it is drawn, because its axes depend on it. */
@Composable
internal fun PlotBox(
    modifier: Modifier = Modifier,
    plot: @Composable (size: Size, text: PlotText, colors: ChartColors) -> Unit,
) {
    val text = rememberPlotText()
    val colors = rememberChartColors()
    BoxWithConstraints(modifier) {
        PictureNeeds { DpSize(width = 0.dp, height = PICTURE_PLOT - maxHeight) }
        plot(Size(width = constraints.maxWidth.toFloat(), height = constraints.maxHeight.toFloat()), text, colors)
    }
}
