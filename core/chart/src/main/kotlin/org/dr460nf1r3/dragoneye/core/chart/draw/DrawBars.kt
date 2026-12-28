package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors

private const val PERCENT = 100f
private val MIN_LINE_WIDTH = 1.5.dp
private val CORNER = 3.dp

/** The [radius] is a part of the width of a bar. Only the last bar of a stack has round corners. */
internal fun DrawScope.drawBars(
    marks: List<BarMark>,
    radius: Float,
    isHorizontal: Boolean,
    colors: ChartColors,
) {
    marks.forEach { mark ->
        val width = if (isHorizontal) mark.area.height else mark.area.width
        val length = if (isHorizontal) mark.area.width else mark.area.height
        val corner = maxOf(a = radius * width, b = minOf(a = CORNER.toPx(), b = width / 2)).coerceAtMost(length)
        val style = mark.bar.series.style
        val line = maxOf(a = style.lineWidth.dp, b = MIN_LINE_WIDTH).toPx()
        val stroke = minOf(a = line, b = width / 2, c = length / 2)
        val color = colors.colorOf(mark.bar.color)
        val opacity = style.fillOpacity / PERCENT
        drawPath(mark.outline(corner, inset = 0f, isHorizontal), color, alpha = opacity)
        drawPath(mark.outline(corner, inset = stroke / 2, isHorizontal), color, style = Stroke(stroke))
        mark.label?.let { label ->
            val background = lerp(start = colors.surface, stop = color, fraction = opacity)
            drawText(label.text, if (label.isInside) colors.textOn(background) else colors.text, label.place)
        }
    }
}

private fun BarMark.outline(
    corner: Float,
    inset: Float,
    isHorizontal: Boolean,
): Path {
    val round = if (bar.isLast) CornerRadius((corner - inset).coerceAtLeast(0f)) else CornerRadius.Zero
    val isBelow = bar.extent.top < bar.extent.base
    val outline =
        when {
            isHorizontal && isBelow -> area.deflate(inset).rounded(topLeft = round, bottomLeft = round)
            isHorizontal -> area.deflate(inset).rounded(topRight = round, bottomRight = round)
            isBelow -> area.deflate(inset).rounded(bottomLeft = round, bottomRight = round)
            else -> area.deflate(inset).rounded(topLeft = round, topRight = round)
        }
    return Path().apply { addRoundRect(outline) }
}

private fun Rect.rounded(
    topLeft: CornerRadius = CornerRadius.Zero,
    topRight: CornerRadius = CornerRadius.Zero,
    bottomRight: CornerRadius = CornerRadius.Zero,
    bottomLeft: CornerRadius = CornerRadius.Zero,
) = RoundRect(rect = this, topLeft = topLeft, topRight = topRight, bottomRight = bottomRight, bottomLeft = bottomLeft)
