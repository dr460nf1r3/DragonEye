package org.dr460nf1r3.dragoneye.core.chart.data

import kotlin.math.abs

/**
 * The times in the [window] where the values change. A cursor that [isSnapping] is always on one of them. Another one
 * is free, because the values stay the same between two stops.
 */
internal class CursorStops(
    times: List<Long>,
    val window: LongRange,
    val isSnapping: Boolean,
) {
    private val times =
        times
            .asSequence()
            .filter { it in window }
            .distinct()
            .sorted()
            .toList()

    /** Where the cursor goes for a finger at the [time], or null if there is nothing to show. */
    fun placeFor(time: Long): Long? =
        when {
            times.isEmpty() -> null
            isSnapping -> times.minBy { abs(it - time) }
            else -> time.coerceIn(window)
        }

    /** The stop that gives the values at the [place]. Null is before the first one. */
    fun stopBefore(place: Long): Long? = times.lastOrNull { it <= place }

    /** The next stop from the [place]. Without a place the first one comes, or the last one on the way back. */
    fun after(
        place: Long?,
        isLater: Boolean,
    ): Long? =
        when {
            place == null -> if (isLater) times.firstOrNull() else times.lastOrNull()
            isLater -> times.firstOrNull { it > place } ?: place
            else -> times.lastOrNull { it < place } ?: place
        }
}
