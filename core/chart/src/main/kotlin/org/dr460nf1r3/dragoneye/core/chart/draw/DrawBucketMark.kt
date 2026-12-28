package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors

private val LINE_WIDTH = 1.5.dp

/** The frame around the bucket at the cursor. */
internal fun DrawScope.drawBucketMark(
    area: Rect,
    colors: ChartColors,
) {
    val width = LINE_WIDTH.toPx()
    val outer = area.inflate(width / 2)
    val level = Size(width = outer.width, height = width)
    val upright = Size(width = width, height = area.height - width)
    drawRect(colors.text, topLeft = outer.topLeft, size = level)
    drawRect(colors.text, topLeft = Offset(x = outer.left, y = area.bottom - width / 2), size = level)
    drawRect(colors.text, topLeft = Offset(x = outer.left, y = area.top + width / 2), size = upright)
    drawRect(colors.text, topLeft = Offset(x = area.right - width / 2, y = area.top + width / 2), size = upright)
}
