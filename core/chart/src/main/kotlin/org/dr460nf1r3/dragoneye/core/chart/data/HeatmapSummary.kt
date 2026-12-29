package org.dr460nf1r3.dragoneye.core.chart.data

/** What a screen reader says about a heatmap: its [buckets] and the cell with the most values. */
internal data class HeatmapSummary(
    val buckets: Int,
    val lowest: String,
    val highest: String,
    val fullest: HeatmapCell?,
    /** The time of the [fullest] cell. */
    val time: Long,
) {
    /** Whether no cell has a colour, so the plot would look like one without data. */
    val isEmpty: Boolean get() = fullest == null
}

/** Null without a bucket. */
internal fun HeatmapModel.summary(): HeatmapSummary? {
    val buckets = columns.flatMap { it.cells }.distinctBy { it.low to it.high }
    val shown = columns.flatMap { column -> column.cells.filter(::isShown).map { it to column.time.last } }
    val fullest = shown.maxByOrNull { (cell, _) -> cell.count }
    return if (buckets.isEmpty()) {
        null
    } else {
        HeatmapSummary(
            buckets = buckets.size,
            lowest = scale.lowestOf(buckets.minBy { it.low }),
            highest = scale.highestOf(buckets.maxBy { it.high }),
            fullest = fullest?.first,
            time = fullest?.second ?: 0,
        )
    }
}
