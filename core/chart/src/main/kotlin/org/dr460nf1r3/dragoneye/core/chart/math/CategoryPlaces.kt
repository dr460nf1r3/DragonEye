package org.dr460nf1r3.dragoneye.core.chart.math

/** A horizontal axis with one place for each of [count] categories. Each category has the same [width] around it. */
internal class CategoryPlaces(
    val count: Int,
) {
    val width: Long = 1000

    val window: LongRange = -width / 2..count.coerceAtLeast(1) * width - width / 2
    val reach: ViewReach = ViewReach(lengths = width..window.last - window.first, bounds = window)

    fun placeOf(index: Int): Long = index * width

    fun indexAt(place: Long): Int {
        val index = Math.floorDiv(place + width / 2, width).toInt()
        return index.coerceIn(minimumValue = 0, maximumValue = (count - 1).coerceAtLeast(0))
    }

    /** The categories whose middle is in the [window]. */
    fun indicesIn(window: LongRange): IntRange {
        val first = Math.floorDiv(window.first + width - 1, width).toInt().coerceAtLeast(0)
        val last = Math.floorDiv(window.last, width).toInt().coerceAtMost(count - 1)
        return first..last
    }
}
