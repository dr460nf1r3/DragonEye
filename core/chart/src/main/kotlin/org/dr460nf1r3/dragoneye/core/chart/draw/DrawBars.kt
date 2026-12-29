package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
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
private val TEXT_EDGE = 2.dp

/** The lines behind the bars end at a text that is not on its bar. Only the [background] is there. */
internal fun DrawScope.drawBars(
    bars: List<PaintedBar>,
    background: Color = Color.Transparent,
) {
    bars.forEach { bar ->
        bar.outside.forEach { area ->
            drawRect(color = background, topLeft = area.topLeft, size = area.size, blendMode = BlendMode.Src)
        }
    }
    bars.forEach { bar ->
        drawPath(bar.area, bar.color, alpha = bar.opacity)
        drawPath(bar.line, bar.color, style = bar.stroke)
        bar.state?.let { drawStateMark(it.mark, it.color) }
        bar.label?.let { drawText(it.text, it.color, it.place) }
    }
}

/** The [radius] is a part of the width of a bar. Only the last bar of a stack has round corners. */
internal fun BarMark.painted(
    radius: Float,
    isHorizontal: Boolean,
    text: PlotText,
    colors: ChartColors,
): PaintedBar {
    val width = if (isHorizontal) area.height else area.width
    val length = if (isHorizontal) area.width else area.height
    val corner = maxOf(a = radius * width, b = minOf(a = text.pixels(CORNER), b = width / 2)).coerceAtMost(length)
    val style = bar.series.style
    val line = text.pixels(maxOf(a = style.lineWidth.dp, b = MIN_LINE_WIDTH))
    val stroke = minOf(a = line, b = width / 2, c = length / 2)
    val color = colors.colorOf(bar.color)
    val opacity = style.fillOpacity / PERCENT
    val background = lerp(start = colors.surface, stop = color, fraction = opacity)
    val places = listOfNotNull(label?.takeIf { !it.isInside }?.area, state?.takeIf { !it.isInside }?.area)
    return PaintedBar(
        area = outline(corner, inset = 0f, isHorizontal),
        line = outline(corner, inset = stroke / 2, isHorizontal),
        stroke = Stroke(stroke),
        color = color,
        opacity = opacity,
        label =
            label?.run {
                PaintedBar.Label(
                    text = this.text,
                    place = place,
                    color = if (isInside) colors.textOn(background) else colors.text,
                )
            },
        state =
            state?.run {
                PaintedBar.State(
                    mark = StateMark(severity = severity, center = center, diameter = diameter),
                    color = if (isInside) colors.textOn(background) else color,
                )
            },
        outside = places.map { it.inflate(text.pixels(TEXT_EDGE)) },
    )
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
