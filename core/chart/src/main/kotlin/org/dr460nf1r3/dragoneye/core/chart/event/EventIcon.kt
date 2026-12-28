package org.dr460nf1r3.dragoneye.core.chart.event

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.draw.EVENT_LINE
import org.dr460nf1r3.dragoneye.core.chart.draw.drawEventIcon
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent

/** The mark that the [event] has below the plot. The text next to it says what it means. */
@Composable
public fun EventIcon(
    event: ChartEvent,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    val density = LocalDensity.current
    val pendingLine = remember(density) { Stroke(with(density) { EVENT_LINE.toPx() }) }
    Canvas(modifier.size(width = 16.dp, height = 10.dp)) { drawEventIcon(event, colors, pendingLine) }
}
