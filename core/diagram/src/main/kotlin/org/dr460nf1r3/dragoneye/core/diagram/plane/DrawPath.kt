package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

internal fun pathOf(points: List<Offset>): Path =
    Path().apply {
        points.forEachIndexed { index, point ->
            if (index == 0) moveTo(x = point.x, y = point.y) else lineTo(x = point.x, y = point.y)
        }
    }

/** An arrow between two points of the screen. Its [spread] is the half width for a length of 1. */
internal fun DrawScope.drawArrow(
    tail: Offset,
    tip: Offset,
    spread: Float,
    color: Color,
    alpha: Float = 1f,
) {
    val side = (tip - tail).run { Offset(x = -y, y = x) } * spread
    val arrow = pathOf(listOf(tip, tail + side, tail - side)).apply { close() }
    drawPath(arrow, color, alpha = alpha)
}

/** The smallest rectangle around all [spaces]. */
internal fun unionOf(spaces: List<Rect>): Rect =
    Rect(
        left = spaces.minOf { it.left },
        top = spaces.minOf { it.top },
        right = spaces.maxOf { it.right },
        bottom = spaces.maxOf { it.bottom },
    )

internal fun boundsOf(points: List<Offset>): Rect =
    Rect(
        left = points.minOf { it.x },
        top = points.minOf { it.y },
        right = points.maxOf { it.x },
        bottom = points.maxOf { it.y },
    )
