package org.dr460nf1r3.dragoneye.core.chart.data

/** The limits of [count] buckets that have the same width in the [window]. There is one more limit than buckets. */
internal class BucketEdges(
    private val window: LongRange,
    val count: Int,
    val textAt: (Int) -> String,
) {
    private val width = (window.last - window.first).toDouble() / count

    fun placeOf(index: Int): Long = window.first + Math.round(index * width)

    fun indicesIn(window: LongRange): IntRange {
        val first = Math.ceil((window.first - this.window.first) / width).toInt().coerceAtLeast(0)
        val last = Math.floor((window.last - this.window.first) / width).toInt().coerceAtMost(count)
        return first..last
    }
}
