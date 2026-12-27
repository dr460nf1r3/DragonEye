package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import kotlin.math.cos
import kotlin.math.sin

// The arc is open at the bottom. The angles go clockwise from the right side.
private const val START = 145f
private const val SWEEP = 250f

// The lower ends of the arc are above the lower end of the circle.
private const val HEIGHT_SHARE = 0.8f
private const val WIDTH_SHARE = 0.16f
private const val LABEL_CHARACTERS = "000 MiB"
private val RANGE_WIDTH = 4.dp
private val RANGE_GAP = 3.dp

/** The [share] is the filled part of the arc. The thin arc around it has the thresholds. */
internal fun DrawScope.drawGauge(
    gauge: GaugeArc,
    share: Float,
    text: PlotText,
    colors: ChartColors,
) {
    val margin = if (gauge.hasLabels) text.lineHeight else 0f
    val side = if (gauge.hasLabels) text.widthOf(LABEL_CHARACTERS) else 0f
    val radius = minOf(a = size.width / 2 - side, b = (size.height - margin) / (1 + HEIGHT_SHARE)).coerceAtLeast(1f)
    val center =
        Offset(x = size.width / 2, y = margin + radius + (size.height - margin - radius * (1 + HEIGHT_SHARE)) / 2)
    val rangeSpace = if (gauge.hasRanges) (RANGE_WIDTH + RANGE_GAP).toPx() else 0f
    val width = radius * WIDTH_SHARE
    val barRadius = radius - rangeSpace - width / 2
    val end = share.coerceIn(minimumValue = 0f, maximumValue = 1f)
    drawPart(
        color = colors.track,
        part = 0f to 1f,
        center = center,
        radius = barRadius,
        stroke = Stroke(width, cap = StrokeCap.Round),
    )
    if (end > 0) {
        drawPart(
            color = colors.colorOf(gauge.color),
            part = 0f to end,
            center = center,
            radius = barRadius,
            stroke = Stroke(width, cap = StrokeCap.Round),
        )
    }
    if (gauge.hasRanges) {
        drawRanges(
            gauge = gauge,
            center = center,
            radius = radius - RANGE_WIDTH.toPx() / 2,
            colors = colors,
        )
    }
    if (gauge.hasLabels) drawRangeLabels(gauge = gauge, center = center, radius = radius, text = text, colors = colors)
}

private fun DrawScope.drawRanges(
    gauge: GaugeArc,
    center: Offset,
    radius: Float,
    colors: ChartColors,
) {
    val gap = RANGE_GAP.toPx() / radius / Math.toRadians(SWEEP.toDouble()).toFloat() / 2
    gauge.ranges.forEach { range ->
        val start = if (range.start > 0) range.start + gap else 0f
        val end = if (range.end < 1) range.end - gap else 1f
        drawPart(
            color = colors.colorOf(range.severity),
            part = start to maxOf(a = start, b = end),
            center = center,
            radius = radius,
            stroke = Stroke(RANGE_WIDTH.toPx()),
        )
    }
}

// A label grows away from the arc, so it never covers it.
private fun DrawScope.drawRangeLabels(
    gauge: GaugeArc,
    center: Offset,
    radius: Float,
    text: PlotText,
    colors: ChartColors,
) {
    gauge.ranges.filter { it.label != null }.forEach { range ->
        val label = text.measure(range.label.orEmpty())
        val angle = Math.toRadians((START + SWEEP * range.start).toDouble())
        val distance = radius + RANGE_GAP.toPx()
        val x = center.x + distance * cos(angle).toFloat()
        val y = center.y + distance * sin(angle).toFloat()
        val left = x - label.size.width * (1 - cos(angle).toFloat()) / 2
        val top = y - label.size.height * (1 - sin(angle).toFloat()) / 2
        drawText(label, colors.quietText, Offset(x = left, y = top))
    }
}

private fun DrawScope.drawPart(
    color: Color,
    part: Pair<Float, Float>,
    center: Offset,
    radius: Float,
    stroke: Stroke,
) {
    drawArc(
        color = color,
        startAngle = START + SWEEP * part.first,
        sweepAngle = SWEEP * (part.second - part.first),
        useCenter = false,
        topLeft = center - Offset(x = radius, y = radius),
        size = Size(width = 2 * radius, height = 2 * radius),
        style = stroke,
    )
}
