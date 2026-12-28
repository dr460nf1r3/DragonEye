package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotLayout
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotText
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

/** A plot of series, whose layout depends on the [inputs]. */
@Composable
internal fun SeriesPlot(
    inputs: StableList<Any>,
    layoutOf: (Size, PlotText) -> PlotLayout,
    draw: DrawScope.(PlotLayout, ChartColors) -> Unit,
    modifier: Modifier = Modifier,
    input: @Composable (PlotFrame) -> Modifier = { Modifier },
) {
    PlotBox(modifier) { size, text, colors ->
        Calculated(size, text, inputs, calculate = { layoutOf(size, text) }) { layout ->
            Canvas(Modifier.fillMaxSize().then(input(layout.frame))) { draw(layout, colors) }
        }
    }
}
