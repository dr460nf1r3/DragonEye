package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.drawText
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.GaugeBar

private const val MARK_ALPHA = 0.5f

/** The [share] is the end of the filled part of the arc. The thin arc around it has the thresholds. */
internal fun DrawScope.drawGauge(
    scene: GaugeScene,
    share: Float,
    colors: ChartColors,
) {
    if (scene.segments.isEmpty()) drawBar(scene, share) else drawSegments(scene, share)
    scene.ranges.forEach { range ->
        drawPart(
            brush = range.brush,
            start = range.start,
            end = range.end,
            frame = scene.rangeFrame,
            stroke = scene.rangeStroke,
        )
    }
    scene.labels.forEach { (place, label) -> drawText(label, colors.quietText, place) }
}

private fun DrawScope.drawBar(
    scene: GaugeScene,
    share: Float,
) {
    val frame = scene.frame
    drawPart(brush = scene.track, start = 0f, end = 1f, frame = frame, stroke = scene.stroke)
    val (start, end) = scene.gauge.filledPart(share)
    if (start < end) {
        val space = scene.capAngle(end)
        val gradient = scene.gradient(end, space)
        if (gradient == null) {
            drawPart(brush = scene.color, start = start, end = end, frame = frame, stroke = scene.stroke)
        } else {
            drawTurnedPart(brush = gradient, start = start, end = end, scene = scene, angle = space)
        }
        val tip = if (share < scene.gauge.neutral) start else end
        drawEndpoint(scene, frame.pointAt(share = tip, distance = frame.radius))
    }
}

// The colours of a sweep gradient start at the right side, so the arc is drawn there and then turned to its place.
private fun DrawScope.drawTurnedPart(
    brush: Brush,
    start: Float,
    end: Float,
    scene: GaugeScene,
    angle: Float,
) = rotate(scene.frame.start - angle, pivot = scene.frame.center) {
    drawPart(brush = brush, start = start, end = end, frame = scene.frame, stroke = scene.stroke, angle = angle)
}

// Ported from packages/grafana-ui/src/components/RadialGauge/RadialArcPathEndpointMarks.tsx of
// Grafana 13.4.0 (Apache-2.0).
private fun DrawScope.drawEndpoint(
    scene: GaugeScene,
    tip: Offset,
) {
    val endpoint = scene.gauge.bar.endpoint
    if (endpoint == GaugeBar.Endpoint.POINT) {
        drawCircle(color = scene.markColor, radius = scene.markRadius, center = tip, alpha = MARK_ALPHA)
    }
    if (endpoint == GaugeBar.Endpoint.GLOW) {
        translate(left = tip.x, top = tip.y) { drawCircle(scene.glow, radius = scene.width, center = Offset.Zero) }
    }
}

/** From the neutral value to the value, or from the start of the arc. */
internal fun GaugeArc.filledPart(share: Float): Pair<Float, Float> {
    val end = share.coerceIn(minimumValue = 0f, maximumValue = 1f)
    return minOf(a = neutral, b = end) to maxOf(a = neutral, b = end)
}

// Ported from packages/grafana-ui/src/components/RadialGauge/RadialBarSegmented.tsx of Grafana 13.4.0 (Apache-2.0).
private fun DrawScope.drawSegments(
    scene: GaugeScene,
    share: Float,
) {
    val (first, last) = scene.gauge.filledPart(share)
    scene.segments.forEach { segment ->
        val isLit = segment.start >= first && segment.start < last
        val brush = if (isLit) segment.brush else scene.track
        drawPart(
            brush = brush,
            start = segment.start,
            end = segment.end,
            frame = scene.frame,
            stroke = scene.stroke,
        )
    }
}

private fun DrawScope.drawPart(
    brush: Brush,
    start: Float,
    end: Float,
    frame: GaugeFrame,
    stroke: Stroke,
    angle: Float = frame.start,
) {
    drawArc(
        brush = brush,
        startAngle = angle + frame.sweep * start,
        sweepAngle = frame.sweep * (end - start),
        useCenter = false,
        topLeft = frame.center - Offset(x = frame.radius, y = frame.radius),
        size = Size(width = 2 * frame.radius, height = 2 * frame.radius),
        style = stroke,
    )
}
