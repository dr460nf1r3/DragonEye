package org.dr460nf1r3.dragoneye.core.chart.math

// More than the pixels of a phone or a tablet, so a picture does not change.
private const val COLUMNS = 4096
private const val SAMPLES_PER_COLUMN = 4

/**
 * The samples that change the drawing of the [window], for a series that has far more of them than the screen has
 * pixels. Each column keeps its ends, its lowest and its highest value.
 */
internal fun List<TimedValue<Extent>>.thinned(
    window: LongRange,
    columns: Int = COLUMNS,
): List<TimedValue<Extent>> {
    val first = binarySearchBy(window.first) { it.time }.let { if (it < 0) -it - 2 else it - 1 }.coerceAtLeast(0)
    val last = binarySearchBy(window.last) { it.time }.let { if (it < 0) -it - 1 else it + 1 }.coerceAtMost(lastIndex)
    val seen = if (first > last) emptyList() else subList(fromIndex = first, toIndex = last + 1)
    if (seen.size <= columns * SAMPLES_PER_COLUMN) return seen
    val length = ((window.last - window.first) / columns).coerceAtLeast(1)
    val thin = mutableListOf<TimedValue<Extent>>()
    var start = 0
    while (start < seen.size) {
        val column = (seen[start].time - window.first).floorDiv(length)
        var end = start + 1
        while (end < seen.size && (seen[end].time - window.first).floorDiv(length) == column) end++
        thin += seen.subList(fromIndex = start, toIndex = end).outline()
        start = end
    }
    return thin
}

private fun List<TimedValue<Extent>>.outline(): List<TimedValue<Extent>> {
    val drawable = filter { it.value?.run { top.isFinite() } == true }
    val lowest = drawable.minByOrNull { it.value?.top ?: 0.0 }
    val highest = drawable.maxByOrNull { it.value?.top ?: 0.0 }
    return listOfNotNull(first(), lowest, highest, last()).distinct().sortedBy { it.time }
}
