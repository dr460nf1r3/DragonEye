package org.dr460nf1r3.dragoneye.core.chart.data

// Rows of few columns keep their height while the table scrolls sideways, because all columns are there.
private const val ALWAYS_THERE = 25

/**
 * The columns that are in the [length] after [from], with one more on each side. The [edges] are the starts of all
 * columns and the end of the last one.
 */
internal fun visibleColumns(
    edges: List<Float>,
    from: Float,
    length: Float,
): IntRange {
    val last = edges.size - 2
    return if (last < ALWAYS_THERE) {
        0..last
    } else {
        val first = edges.columnAt(from)
        (first - 1).coerceAtLeast(0)..(edges.columnAt(from + length) + 1).coerceAtMost(last)
    }
}

private fun List<Float>.columnAt(position: Float): Int {
    val found = binarySearch(position)
    return (if (found >= 0) found else -found - 2).coerceAtLeast(0)
}
