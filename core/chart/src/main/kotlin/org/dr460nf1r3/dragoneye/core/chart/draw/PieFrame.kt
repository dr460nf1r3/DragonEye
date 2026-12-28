package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.dr460nf1r3.dragoneye.core.chart.data.PieItem
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** The place of a pie chart on the screen. The [inner] radius of a pie is zero. */
internal data class PieFrame(
    val center: Offset,
    val outer: Float,
    val inner: Float,
)

private const val RING_SHARE = 3
private const val PIE_LABEL_SHARE = 6
private const val GROWTH = 0.03f
private const val SMALLEST_LABEL_ANGLE = 0.3
private const val FULL_CIRCLE = 2 * PI

/**
 * The largest pie that still has space for a slice that grows.
 * Ported from public/app/plugins/panel/piechart/PieChart.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun pieFrame(
    size: Size,
    isDonut: Boolean,
    thinnestRing: Float,
): PieFrame {
    val outer = size.minDimension / 2 / (1 + GROWTH)
    val ring = if (isDonut) maxOf(a = outer / RING_SHARE, b = thinnestRing).coerceAtMost(outer) else outer
    return PieFrame(center = Offset(x = size.width / 2, y = size.height / 2), outer = outer, inner = outer - ring)
}

/** The slice at the [place], or null outside the ring. */
internal fun PieFrame.itemAt(
    place: Offset,
    items: List<PieItem>,
): PieItem? {
    val share = shareAt(place)
    return items
        .takeIf { (place - center).getDistance() in inner..outer }
        ?.find { it.share != null && share >= it.start && share < it.start + it.share }
}

/**
 * The middle of the label.
 * Ported from public/app/plugins/panel/piechart/PieChart.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun PieFrame.labelCenter(item: PieItem): Offset {
    val inside = if (inner == 0f) outer / PIE_LABEL_SHARE else inner
    return pointAt(share = item.start + (item.share ?: 0.0) / 2, radius = (outer + inside) / 2)
}

/** Whether a [label] at its place is only over the slice of the [item]. */
internal fun PieFrame.holds(
    item: PieItem,
    label: Size,
): Boolean {
    val share = item.share ?: return false
    val middle = labelCenter(item)
    val area = Rect(middle - Offset(x = label.width / 2, y = label.height / 2), label)
    val nearest =
        Offset(
            x = center.x.coerceIn(minimumValue = area.left, maximumValue = area.right),
            y = center.y.coerceIn(minimumValue = area.top, maximumValue = area.bottom),
        )
    val corners = listOf(area.topLeft, area.topRight, area.bottomLeft, area.bottomRight)
    return share * FULL_CIRCLE >= SMALLEST_LABEL_ANGLE &&
        (nearest - center).getDistance() >= inner &&
        corners.all { itemAt(it, listOf(item)) != null }
}

/** The place at a distance of [radius] from the center. A share of zero is at the top, and it goes clockwise. */
internal fun PieFrame.pointAt(
    share: Double,
    radius: Float,
): Offset {
    val angle = share * FULL_CIRCLE
    return center + Offset(x = (sin(angle) * radius).toFloat(), y = (-cos(angle) * radius).toFloat())
}

/** The frame of the selected slice. */
internal fun PieFrame.grown(emphasis: Float): PieFrame {
    val factor = 1 + GROWTH * emphasis
    return copy(outer = outer * factor, inner = inner * factor)
}

private fun PieFrame.shareAt(place: Offset): Double {
    val share = atan2(y = (place.x - center.x).toDouble(), x = (center.y - place.y).toDouble()) / FULL_CIRCLE
    return if (share < 0) share + 1 else share
}
