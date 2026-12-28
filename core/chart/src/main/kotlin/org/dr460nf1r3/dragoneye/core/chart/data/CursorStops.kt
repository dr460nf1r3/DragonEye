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
            isSnapping -> listOfNotNull(stopBefore(time), times.getOrNull(firstAfter(time))).minBy { abs(it - time) }
            else -> time.coerceIn(window)
        }

    /** The stop that gives the values at the [place]. Null is before the first one. */
    fun stopBefore(place: Long): Long? = times.getOrNull(firstAfter(place) - 1)

    /** The next stop from the [place]. Without a place the first one comes, or the last one on the way back. */
    fun after(
        place: Long?,
        isLater: Boolean,
    ): Long? =
        when {
            place == null -> if (isLater) times.firstOrNull() else times.lastOrNull()
            isLater -> times.getOrNull(firstAfter(place)) ?: place
            else -> stopBefore(place - 1) ?: place
        }

    // A finger asks for many places in a second, so this does not read all of the times.
    private fun firstAfter(place: Long): Int {
        val index = times.binarySearch(place)
        return if (index >= 0) index + 1 else -index - 1
    }
}
