package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.SweepGradientShader
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.GaugeBar

private const val FULL_CIRCLE = 360f
private const val LABEL_CHARACTERS = "000 MiB"
private const val MARK_SHARE = 0.4f
private const val MARK_ALPHA = 0.5f
private const val GLOW_ALPHA = 0.7f
private const val CAP_ANGLE = 20f
private val LARGEST_MARK = 8.dp
private val RANGE_WIDTH = 4.dp
private val RANGE_GAP = 3.dp

/** The [share] is the end of the filled part of the arc. The thin arc around it has the thresholds. */
internal fun DrawScope.drawGauge(
    gauge: GaugeArc,
    share: Float,
    text: PlotText,
    colors: ChartColors,
) {
    val margin = if (gauge.hasLabels) text.lineHeight else 0f
    val side = if (gauge.hasLabels) text.widthOf(LABEL_CHARACTERS) else 0f
    val frame = gaugeFrame(size = size, isCircle = gauge.isCircle, margin = margin, side = side)
    val rangeSpace = if (gauge.hasRanges) (RANGE_WIDTH + RANGE_GAP).toPx() else 0f
    val width = frame.barWidth(gauge.bar.widthFactor)
    val barFrame = frame.copy(radius = (frame.radius - rangeSpace - width / 2).coerceAtLeast(1f))
    if (gauge.bar.segments > 1) {
        drawSegments(gauge = gauge, share = share, frame = barFrame, width = width, colors = colors)
    } else {
        drawBar(gauge = gauge, share = share, frame = barFrame, width = width, colors = colors)
    }
    if (gauge.hasRanges) {
        drawRanges(
            gauge = gauge,
            frame = frame.copy(radius = frame.radius - RANGE_WIDTH.toPx() / 2),
            colors = colors,
        )
    }
    if (gauge.hasLabels) drawRangeLabels(gauge = gauge, frame = frame, text = text, colors = colors)
}

private fun DrawScope.drawBar(
    gauge: GaugeArc,
    share: Float,
    frame: GaugeFrame,
    width: Float,
    colors: ChartColors,
) {
    val stroke = Stroke(width, cap = if (gauge.bar.isRounded) StrokeCap.Round else StrokeCap.Butt)
    drawPart(brush = SolidColor(colors.track), part = 0f to 1f, frame = frame, stroke = stroke)
    val filled = gauge.filledPart(share)
    if (filled.first < filled.second) {
        if (gauge.bar.hasGradient) {
            val stops = colors.passedColors(filled.second, gauge.ranges, gauge.color)
            drawGradientPart(stops = stops, part = filled, frame = frame, stroke = stroke)
        } else {
            drawPart(brush = SolidColor(colors.colorOf(gauge.color)), part = filled, frame = frame, stroke = stroke)
        }
        val tip = if (share < gauge.neutral) filled.first else filled.second
        drawEndpoint(
            gauge = gauge,
            tip = frame.pointAt(share = tip, distance = frame.radius),
            width = width,
            colors = colors,
        )
    }
}

// Ported from packages/grafana-ui/src/components/RadialGauge/RadialArcPathEndpointMarks.tsx of
// Grafana 13.4.0 (Apache-2.0).
private fun DrawScope.drawEndpoint(
    gauge: GaugeArc,
    tip: Offset,
    width: Float,
    colors: ChartColors,
) {
    val color = colors.colorOf(gauge.color)
    if (gauge.bar.endpoint == GaugeBar.Endpoint.POINT) {
        val radius = minOf(a = width / 2 * MARK_SHARE, b = LARGEST_MARK.toPx())
        drawCircle(color = colors.textOn(color), radius = radius, center = tip, alpha = MARK_ALPHA)
    }
    if (gauge.bar.endpoint == GaugeBar.Endpoint.GLOW) {
        val halo = listOf(color.copy(alpha = GLOW_ALPHA), Color.Transparent)
        drawCircle(Brush.radialGradient(halo, center = tip, radius = width), radius = width, center = tip)
    }
}

/** From the neutral value to the value, or from the start of the arc. */
internal fun GaugeArc.filledPart(share: Float): Pair<Float, Float> {
    val end = share.coerceIn(minimumValue = 0f, maximumValue = 1f)
    return minOf(a = neutral, b = end) to maxOf(a = neutral, b = end)
}

// Ported from packages/grafana-ui/src/components/RadialGauge/RadialBarSegmented.tsx of Grafana 13.4.0 (Apache-2.0).
private fun DrawScope.drawSegments(
    gauge: GaugeArc,
    share: Float,
    frame: GaugeFrame,
    width: Float,
    colors: ChartColors,
) {
    val (first, last) = gauge.filledPart(share)
    val segments =
        frame.segments(gauge.bar.segments, gauge.bar.segmentSpacing, innerRadius = (frame.radius - width / 2) / density)
    segments.forEach { segment ->
        val isLit = segment.first >= first && segment.first < last
        val color = if (isLit) colors.colorAt(segment.first, gauge.ranges, gauge.color) else colors.track
        drawPart(brush = SolidColor(color), part = segment, frame = frame, stroke = Stroke(width))
    }
}

private fun DrawScope.drawRanges(
    gauge: GaugeArc,
    frame: GaugeFrame,
    colors: ChartColors,
) {
    val gap = RANGE_GAP.toPx() / frame.radius / Math.toRadians(frame.sweep.toDouble()).toFloat() / 2
    gauge.ranges.forEach { range ->
        val start = if (range.start > 0) range.start + gap else 0f
        val end = if (range.end < 1) range.end - gap else 1f
        drawPart(
            brush = SolidColor(colors.colorOf(range.severity)),
            part = start to maxOf(a = start, b = end),
            frame = frame,
            stroke = Stroke(RANGE_WIDTH.toPx()),
        )
    }
}

// A label grows away from the arc, so it never covers it.
private fun DrawScope.drawRangeLabels(
    gauge: GaugeArc,
    frame: GaugeFrame,
    text: PlotText,
    colors: ChartColors,
) {
    gauge.ranges.filter { it.label != null }.forEach { range ->
        val label = text.measure(range.label.orEmpty())
        val point = frame.pointAt(share = range.start, distance = frame.radius + RANGE_GAP.toPx())
        val direction = frame.pointAt(range.start, distance = 1f) - frame.center
        val left = point.x - label.size.width * (1 - direction.x) / 2
        val top = point.y - label.size.height * (1 - direction.y) / 2
        drawText(label, colors.quietText, Offset(x = left, y = top))
    }
}

// The colours of a sweep gradient start at the right side, so the arc is drawn there and then turned to its place. The
// space before the first colour is for the round end of the bar.
private fun DrawScope.drawGradientPart(
    stops: List<Pair<Float, Color>>,
    part: Pair<Float, Float>,
    frame: GaugeFrame,
    stroke: Stroke,
) {
    val space = ((FULL_CIRCLE - frame.sweep * part.second) / 2).coerceIn(minimumValue = 0f, maximumValue = CAP_ANGLE)
    val places = stops.map { (share, color) -> (space + share * frame.sweep) / FULL_CIRCLE to color }
    rotate(frame.start - space, pivot = frame.center) {
        drawPart(
            brush = ShaderBrush(SweepGradientShader(frame.center, places.map { it.second }, places.map { it.first })),
            part = part,
            frame = frame,
            stroke = stroke,
            start = space,
        )
    }
}

private fun DrawScope.drawPart(
    brush: Brush,
    part: Pair<Float, Float>,
    frame: GaugeFrame,
    stroke: Stroke,
    start: Float = frame.start,
) {
    drawArc(
        brush = brush,
        startAngle = start + frame.sweep * part.first,
        sweepAngle = frame.sweep * (part.second - part.first),
        useCenter = false,
        topLeft = frame.center - Offset(x = frame.radius, y = frame.radius),
        size = Size(width = 2 * frame.radius, height = 2 * frame.radius),
        style = stroke,
    )
}
