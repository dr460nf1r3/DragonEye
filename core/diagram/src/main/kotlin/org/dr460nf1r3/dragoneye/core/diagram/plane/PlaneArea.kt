package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path

// Half of the 48 dp that Android wants for each target.
private const val REACH = 24f

/** The place of an element. The unit is the one of the plane, so the element grows with the zoom. */
@Immutable
internal sealed interface PlaneArea {
    val middle: Offset

    data class Disc(
        val center: Offset,
        val radius: Float,
    ) : PlaneArea {
        override val middle get() = center
    }

    /** An element that keeps its size during a zoom, so its [radius] is in dp. */
    data class Mark(
        val center: Offset,
        val radius: Float,
    ) : PlaneArea {
        override val middle get() = center
    }

    data class Box(
        val rect: Rect,
    ) : PlaneArea {
        override val middle get() = rect.center
    }

    data class Line(
        val points: List<Offset>,
    ) : PlaneArea {
        override val middle get() = points.pointAt(share = 0.5f)
        val path: Path by lazy { pathOf(points) }
    }
}

/** The upper one of the elements below the [touch], or else the nearest one whose target has the touch in it. */
internal fun List<PlaneItem>.itemAt(
    touch: Offset,
    place: PlanePlace,
): PlaneItem? {
    val found =
        mapNotNull { item ->
            val outline = item.area.outlineOn(place)
            val distance = outline.distanceTo(touch)
            val space = (REACH * place.density - outline.halfSize).coerceAtLeast(0f)
            if (distance <= space) item to distance else null
        }
    return found.lastOrNull { (_, distance) -> distance == 0f }?.first ?: found.minByOrNull { it.second }?.first
}
