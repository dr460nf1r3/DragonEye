package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.max

/** An element as it is on the screen, in pixels. */
internal sealed interface Outline {
    val halfSize: Float

    /** Zero for a point inside of the element. */
    fun distanceTo(point: Offset): Float

    class Round(
        private val center: Offset,
        override val halfSize: Float,
    ) : Outline {
        override fun distanceTo(point: Offset) = ((point - center).getDistance() - halfSize).coerceAtLeast(0f)
    }

    class Rectangle(
        private val rect: Rect,
    ) : Outline {
        override val halfSize = rect.minDimension / 2

        override fun distanceTo(point: Offset) =
            Offset(
                x = max(a = rect.left - point.x, b = point.x - rect.right).coerceAtLeast(0f),
                y = max(a = rect.top - point.y, b = point.y - rect.bottom).coerceAtLeast(0f),
            ).getDistance()
    }

    class Track(
        private val points: List<Offset>,
    ) : Outline {
        override val halfSize = 0f

        override fun distanceTo(point: Offset) =
            points.zipWithNext { start, end -> point.distanceTo(start, end) }.minOrNull() ?: Float.POSITIVE_INFINITY
    }
}

internal fun PlaneArea.outlineOn(place: PlanePlace): Outline =
    when (this) {
        is PlaneArea.Disc -> {
            Outline.Round(place.toScreen(center), radius * place.view.scale)
        }

        is PlaneArea.Mark -> {
            Outline.Round(place.toScreen(center), radius * place.density)
        }

        is PlaneArea.Box -> {
            Outline
                .Rectangle(Rect(topLeft = place.toScreen(rect.topLeft), bottomRight = place.toScreen(rect.bottomRight)))
        }

        is PlaneArea.Line -> {
            Outline.Track(points.map(place::toScreen))
        }
    }

internal fun Offset.distanceTo(
    start: Offset,
    end: Offset,
): Float {
    val way = end - start
    val length = way.getDistanceSquared()
    val share =
        if (length ==
            0f
        ) {
            0f
        } else {
            ((this - start).run { x * way.x + y * way.y } / length).coerceIn(minimumValue = 0f, maximumValue = 1f)
        }
    return (this - start - way * share).getDistance()
}
