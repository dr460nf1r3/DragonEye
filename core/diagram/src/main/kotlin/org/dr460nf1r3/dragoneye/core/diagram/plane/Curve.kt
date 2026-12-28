package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp

private const val STEPS = 8

/** The line through the [points] with a curve in place of each corner, as short pieces. */
internal fun curveOf(points: List<Offset>): List<Offset> {
    val corners =
        points.windowed(size = 3) { (before, corner, after) -> Triple(first = before, second = corner, third = after) }
    if (corners.isEmpty()) return points
    return buildList {
        add(points.first())
        corners.forEach { (before, corner, after) ->
            val start = lerp(start = before, stop = corner, fraction = 0.5f)
            val end = lerp(start = corner, stop = after, fraction = 0.5f)
            repeat(STEPS + 1) { step ->
                val share = step / STEPS.toFloat()
                add(
                    lerp(
                        start = lerp(start, corner, share),
                        stop = lerp(start = corner, stop = end, fraction = share),
                        fraction = share,
                    ),
                )
            }
        }
        add(points.last())
    }
}

/** The line without the first [start] and the last [end] units. Empty if nothing stays. */
internal fun List<Offset>.cut(
    start: Float,
    end: Float,
): List<Offset> = withoutStart(start).reversed().withoutStart(end).reversed()

/** The point after this [share] of the length. */
internal fun List<Offset>.pointAt(share: Float): Offset =
    withoutStart(zipWithNext { from, to -> (to - from).getDistance() }.sum() * share).firstOrNull() ?: last()

private fun List<Offset>.withoutStart(length: Float): List<Offset> {
    var rest = length
    zipWithNext().forEachIndexed { index, (from, to) ->
        val piece = (to - from).getDistance()
        if (rest < piece) return listOf(lerp(start = from, stop = to, fraction = rest / piece)) + drop(index + 1)
        rest -= piece
    }
    return emptyList()
}
