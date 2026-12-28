package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.PieItem
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import kotlin.math.PI

private const val TOP = -90f
private const val FULL_CIRCLE = 360f
private const val QUIET_SHARE = 0.5f
private const val GAPS_IN_SLICE = 3
private val GAP = 1.5.dp

/**
 * The slices with their labels. The gaps between them are holes in the layer, because the panel has more than one
 * background. The layer must thus have a buffer of its own.
 * Ported from public/app/plugins/panel/piechart/PieChart.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun DrawScope.drawPie(
    slices: List<PieSlice>,
    frame: PieFrame,
    look: PieLook,
    colors: ChartColors,
) {
    val grown = frame.grown(look.emphasis)
    if (slices.isEmpty()) drawSlice(frame = frame, start = 0.0, share = 1.0, color = colors.track)
    slices.forEach { slice ->
        val item = slice.item
        val isSelected = item.key == look.selected
        val strength = if (isSelected || look.selected == null) 1f else 1f - (1f - QUIET_SHARE) * look.emphasis
        val place = if (isSelected) grown else frame
        val color = lerp(start = colors.surface, stop = colors.colorOf(item.value.color), fraction = strength)
        drawSlice(frame = place, start = item.start, share = item.share ?: 0.0, color = color)
        val middle = place.labelCenter(item)
        translate(left = middle.x, top = middle.y) {
            val textColor = colors.textOn(color)
            slice.state?.let { drawStateMark(it, textColor) }
            slice.label?.let { drawText(it.text, textColor, it.place) }
        }
    }
    drawHole(frame, grown, slices.firstOrNull { it.item.key == look.selected }?.item)
    val end = frame.grown(1f).outer + 1
    if (slices.size > 1) slices.forEach { drawGap(it.item, frame, end) }
}

private fun DrawScope.drawSlice(
    frame: PieFrame,
    start: Double,
    share: Double,
    color: Color,
    blendMode: BlendMode = BlendMode.SrcOver,
) {
    val radius = if (blendMode == BlendMode.Clear) frame.inner else frame.outer
    drawArc(
        color = color,
        startAngle = TOP + (start * FULL_CIRCLE).toFloat(),
        sweepAngle = (share * FULL_CIRCLE).toFloat(),
        useCenter = true,
        topLeft = frame.center - Offset(radius, radius),
        size = Size(width = radius * 2, height = radius * 2),
        blendMode = blendMode,
    )
}

// The hole of a donut is cut out of the layer, because the width of a ring changes with each frame of the selection.
private fun DrawScope.drawHole(
    frame: PieFrame,
    grown: PieFrame,
    selected: PieItem?,
) {
    if (frame.inner <= 0) return
    if (selected != null) {
        drawSlice(
            frame = grown,
            start = selected.start,
            share = selected.share ?: 0.0,
            color = Color.Black,
            blendMode = BlendMode.Clear,
        )
    }
    drawCircle(color = Color.Black, radius = frame.inner, center = frame.center, blendMode = BlendMode.Clear)
}

// A thin slice would only be a gap.
private fun DrawScope.drawGap(
    item: PieItem,
    frame: PieFrame,
    end: Float,
) {
    val length = (item.share ?: 0.0) * 2 * PI * frame.outer
    if (length < GAP.toPx() * GAPS_IN_SLICE) return
    drawLine(
        color = Color.Black,
        start = frame.pointAt(item.start, frame.inner),
        end = frame.pointAt(item.start, end),
        strokeWidth = GAP.toPx(),
        blendMode = BlendMode.Clear,
    )
}
