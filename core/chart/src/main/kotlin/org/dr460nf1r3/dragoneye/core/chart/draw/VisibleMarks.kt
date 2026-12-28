package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset

/** The [marks] in the visible part of an XY chart. The first one has the place [first] in the order of the chart. */
internal class VisibleMarks(
    private val first: Long,
    private val marks: List<XyMark>,
) {
    fun markAt(place: Long): XyMark? = marks.getOrNull((place - first).toInt())

    /** The point nearest to a finger, or null if it touches none. A large point is touched on its whole area. */
    fun nearestTo(
        position: Offset,
        reach: Float,
    ): Long? {
        var nearest = -1
        var shortest = Float.POSITIVE_INFINITY
        for (index in marks.indices) {
            val mark = marks[index]
            val distance = (mark.center - position).getDistance()
            if (distance < shortest && distance <= maxOf(a = reach, b = mark.radius)) {
                nearest = index
                shortest = distance
            }
        }
        return if (nearest < 0) null else first + nearest
    }
}
