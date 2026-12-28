package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.geometry.Offset
import org.dr460nf1r3.dragoneye.core.diagram.dimension.FARTHEST
import org.dr460nf1r3.dragoneye.core.diagram.plane.bendOf
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.tan

/** The [corners] are shares of the way between the [first] ends, so a line that moved later keeps them there. */
internal fun bentLine(
    start: Offset,
    end: Offset,
    corners: List<Offset>,
    first: Pair<Offset, Offset>,
): List<Offset> {
    val way = first.second - first.first
    return listOf(start) + corners.map { (first.first + Offset(x = it.x * way.x, y = it.y * way.y)).nearby() } + end
}

private fun Offset.nearby() =
    Offset(
        x = x.coerceIn(minimumValue = -FARTHEST, maximumValue = FARTHEST),
        y = y.coerceIn(minimumValue = -FARTHEST, maximumValue = FARTHEST),
    )

/**
 * The curve of a corner takes at most half of the pieces next to it. Ported from
 * public/app/plugins/panel/canvas/components/connections/ConnectionSVG.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun roundedLine(
    points: List<Offset>,
    radius: Float,
): List<Offset> {
    if (radius <= 0f || points.size <= 2) return points
    val corners =
        points.windowed(size = 3).flatMap { (before, corner, after) ->
            val turn = (after - corner).angle - (corner - before).angle
            val wanted = abs(radius * tan(turn / 2))
            val space = minOf(a = (corner - before).getDistance(), b = (after - corner).getDistance()) / 2
            val length = wanted.coerceAtMost(space)
            if (length == 0f) {
                listOf(corner)
            } else {
                bendOf(
                    start = corner + (before - corner) * (length / (before - corner).getDistance()),
                    corner = corner,
                    end = corner + (after - corner) * (length / (after - corner).getDistance()),
                )
            }
        }
    return listOf(points.first()) + corners + points.last()
}

private val Offset.angle: Float get() = atan2(y = y, x = x)
