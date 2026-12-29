package org.dr460nf1r3.dragoneye.core.chart.data

/** All buckets of one time, from the lowest one. */
internal data class HeatmapColumn(
    val time: LongRange,
    val cells: List<HeatmapCell>,
)
