package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size

/** Space for a plot, whose layout needs the size in pixels. */
@Composable
internal fun PlotBox(
    modifier: Modifier = Modifier,
    content: @Composable (Size) -> Unit,
) {
    BoxWithConstraints(modifier) {
        content(Size(width = constraints.maxWidth.toFloat(), height = constraints.maxHeight.toFloat()))
    }
}
