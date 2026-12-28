package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private const val FULL_CIRCLE = 360f

// The arc is open at the bottom. The angles go clockwise from the right side.
private const val ARC_START = 145f
private const val ARC_SWEEP = 250f
private const val TOP = -90f

// The lower ends of the arc are above the lower end of the circle.
private const val ARC_HEIGHT = 0.8f
private const val BAR_SHARE = 3
private const val MIN_BAR_WIDTH = 2f
private const val WIDEST_GAP = 1.5f
private const val MIN_GAP = 2f
private const val MIN_SEGMENT = 3f

/** The place of the arc on the screen. A share of 0 is its start, and 1 is its end. */
internal data class GaugeFrame(
    val center: Offset,
    val radius: Float,
    val isCircle: Boolean,
) {
    val start: Float = if (isCircle) TOP else ARC_START
    val sweep: Float = if (isCircle) FULL_CIRCLE else ARC_SWEEP
}

private fun GaugeFrame.angleOf(share: Float): Float = start + sweep * share

internal fun GaugeFrame.pointAt(
    share: Float,
    distance: Float,
): Offset {
    val angle = angleOf(share) * PI / (FULL_CIRCLE / 2)
    return center + Offset(x = distance * cos(angle).toFloat(), y = distance * sin(angle).toFloat())
}

/** The largest arc with a [margin] above it and a space of [side] next to it. */
internal fun gaugeFrame(
    size: Size,
    isCircle: Boolean,
    margin: Float,
    side: Float,
): GaugeFrame {
    val below = if (isCircle) 1f else ARC_HEIGHT
    val bottom = if (isCircle) margin else 0f
    val height = size.height - margin - bottom
    val radius = minOf(a = size.width / 2 - side, b = height / (1 + below)).coerceAtLeast(1f)
    val center = Offset(x = size.width / 2, y = margin + radius + (height - radius * (1 + below)) / 2)
    return GaugeFrame(center = center, radius = radius, isCircle = isCircle)
}

/**
 * Ported from calculateDimensions in packages/grafana-ui/src/components/RadialGauge/utils.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
internal fun GaugeFrame.barWidth(factor: Double): Float =
    (factor * radius / BAR_SHARE)
        .toFloat()
        .coerceIn(minimumValue = minOf(a = MIN_BAR_WIDTH, b = radius), maximumValue = radius)

/**
 * The start and the end of each segment. A small gauge has fewer of them.
 * Ported from getOptimalSegmentCount in packages/grafana-ui/src/components/RadialGauge/utils.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
internal fun GaugeFrame.segments(
    count: Int,
    spacing: Double,
    innerRadius: Float,
): List<Pair<Float, Float>> {
    val gap = (spacing * maxOf(a = sweep / WIDEST_GAP / count, b = MIN_GAP)).toFloat()
    val length = 2 * PI * innerRadius * sweep / FULL_CIRCLE
    val fitting = minOf(a = floor(length / (gap + MIN_SEGMENT)).toInt(), b = count).coerceAtLeast(1)
    return List(fitting) { index ->
        val start = index.toFloat() / fitting
        start to maxOf(a = start, b = (index + 1f) / fitting - gap / sweep)
    }
}
