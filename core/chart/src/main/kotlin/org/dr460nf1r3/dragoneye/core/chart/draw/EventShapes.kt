package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

internal val BAR = 5.dp
internal val TRIANGLE = 9.dp
internal val EVENT_LINE = 1.dp

internal fun DrawScope.drawAnnotationBar(
    color: Color,
    start: Offset,
    width: Float,
) {
    val height = BAR.toPx()
    drawRect(color, topLeft = start - Offset(x = 0f, y = height / 2), size = Size(width = width, height = height))
}

internal fun Path.addTriangle(
    x: Float,
    top: Float,
    side: Float,
) {
    moveTo(x = x, y = top)
    lineTo(x = x + side / 2, y = top + side)
    lineTo(x = x - side / 2, y = top + side)
    close()
}

internal fun DrawScope.drawPendingBar(
    color: Color,
    start: Offset,
    width: Float,
    line: Stroke,
) = drawRoundRect(
    color = color,
    topLeft = start + Offset(x = line.width / 2, y = (line.width - BAR.toPx()) / 2),
    size = Size(width = width - line.width, height = BAR.toPx() - line.width),
    cornerRadius = CornerRadius(BAR.toPx() / 2),
    style = line,
)
