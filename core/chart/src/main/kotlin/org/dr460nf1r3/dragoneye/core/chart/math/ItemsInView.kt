package org.dr460nf1r3.dragoneye.core.chart.math

// A row with few items stays complete, so that a scroll does not compose anything.
private const val ALWAYS_THERE = 25

/** The items of [count] that a view of the [length] shows, with one more at each end. Each item needs one [step]. */
internal fun itemsInView(
    from: Int,
    length: Int,
    step: Int,
    count: Int,
): IntRange =
    if (count <= ALWAYS_THERE) {
        0 until count
    } else {
        val places = 0 until count
        (from / step - 1).coerceIn(places)..((from + length) / step + 1).coerceIn(places)
    }
