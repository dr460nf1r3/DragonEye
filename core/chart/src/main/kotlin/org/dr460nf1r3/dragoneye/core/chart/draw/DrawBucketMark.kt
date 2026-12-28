package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors

private val LINE_WIDTH = 1.5.dp

/** The frame around the bucket at the cursor. */
internal fun DrawScope.drawBucketMark(
    area: Rect,
    colors: ChartColors,
) = drawRect(color = colors.text, topLeft = area.topLeft, size = area.size, style = Stroke(LINE_WIDTH.toPx()))
