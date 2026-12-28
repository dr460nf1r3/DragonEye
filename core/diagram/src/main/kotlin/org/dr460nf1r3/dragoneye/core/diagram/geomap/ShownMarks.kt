package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.collection.MutableLongSet
import androidx.collection.MutableObjectList
import androidx.collection.ObjectList
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace

private const val SPOTS = 0x10000L
private const val LAST_SPOT = 0xFFFF
private const val SIGHTS = 0x100000000L
private const val LAST_SIGHT = 0xFFFFFFFFL

// Two marks with the same look and with less than this distance in dp are not two marks for the eye.
private const val SAME = 2

/** Finds the visible ones of the [marks]. It uses its memory again, because a pan needs them in each frame. */
internal class ShownMarks(
    private val marks: List<MapMark>,
) {
    private val largest = marks.maxOfOrNull { it.radius } ?: 0f
    private val shown = MutableObjectList<MapMark>()
    private val taken = MutableLongSet()

    /** Without the marks that another one covers. The next call changes the list. */
    fun visibleIn(place: PlanePlace): ObjectList<MapMark> {
        shown.clear()
        taken.clear()
        val pixel = SAME * place.density
        val visible = place.visible.inflate(2 * largest * place.density / place.view.scale)
        marks.forEach { mark ->
            if (visible.contains(mark.at)) {
                val spot = place.toScreen(mark.at) / pixel
                if (taken.add(keyOf(column = spot.x.toInt(), row = spot.y.toInt(), sight = mark.sight))) shown += mark
            }
        }
        return shown
    }

    // A window has less than 65,536 columns and rows, so a mark does not need an object as its key.
    private fun keyOf(
        column: Int,
        row: Int,
        sight: Int,
    ): Long {
        val spot = (column and LAST_SPOT) * SPOTS + (row and LAST_SPOT)
        return spot * SIGHTS + (sight.toLong() and LAST_SIGHT)
    }
}
