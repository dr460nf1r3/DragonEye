package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.PieItem
import org.dr460nf1r3.dragoneye.core.chart.data.texts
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
    items: List<PieItem>,
    frame: PieFrame,
    look: PieLook,
    colors: ChartColors,
    text: PlotText,
) {
    val slices = items.filter { it.share != null && it.share > 0 }
    if (slices.isEmpty()) drawSlice(frame = frame, start = 0.0, share = 1.0, color = colors.track)
    slices.forEach { item ->
        val isSelected = item.key == look.selected
        val strength = if (isSelected || look.selected == null) 1f else 1f - (1f - QUIET_SHARE) * look.emphasis
        val place = if (isSelected) frame.grown(look.emphasis) else frame
        val color = lerp(start = colors.surface, stop = colors.colorOf(item.value.color), fraction = strength)
        drawSlice(frame = place, start = item.start, share = item.share ?: 0.0, color = color)
        labelOf(item = item, frame = frame, look = look, text = text)?.let {
            drawLabel(it, place.labelCenter(item), colors.textOn(color))
        }
    }
    if (slices.size > 1) slices.forEach { drawGap(it, frame) }
}

private fun DrawScope.drawSlice(
    frame: PieFrame,
    start: Double,
    share: Double,
    color: Color,
) {
    val isRing = frame.inner > 0
    val radius = if (isRing) (frame.outer + frame.inner) / 2 else frame.outer
    drawArc(
        color = color,
        startAngle = TOP + (start * FULL_CIRCLE).toFloat(),
        sweepAngle = (share * FULL_CIRCLE).toFloat(),
        useCenter = !isRing,
        topLeft = frame.center - Offset(radius, radius),
        size = Size(width = radius * 2, height = radius * 2),
        style = if (isRing) Stroke(frame.outer - frame.inner) else Fill,
    )
}

// A thin slice would only be a gap.
private fun DrawScope.drawGap(
    item: PieItem,
    frame: PieFrame,
) {
    val length = (item.share ?: 0.0) * 2 * PI * frame.outer
    if (length < GAP.toPx() * GAPS_IN_SLICE) return
    drawLine(
        color = Color.Black,
        start = frame.pointAt(item.start, frame.inner),
        end = frame.pointAt(item.start, frame.grown(1f).outer + 1),
        strokeWidth = GAP.toPx(),
        blendMode = BlendMode.Clear,
    )
}

private fun labelOf(
    item: PieItem,
    frame: PieFrame,
    look: PieLook,
    text: PlotText,
): TextLayoutResult? {
    if (look.labels.isEmpty()) return null
    val label = text.measureLines(item.texts(look.labels))
    val size = Size(width = label.size.width.toFloat(), height = label.size.height.toFloat())
    return label.takeIf { frame.holds(item, size) }
}

private fun DrawScope.drawLabel(
    label: TextLayoutResult,
    center: Offset,
    color: Color,
) {
    val corner = center - Offset(x = label.size.width / 2f, y = label.size.height / 2f)
    drawText(label, color, corner)
}
