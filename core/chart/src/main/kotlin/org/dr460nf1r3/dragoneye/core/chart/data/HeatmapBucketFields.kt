package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/**
 * The buckets of the result that the cells of a heatmap come from. All cells of the first time are before those
 * of the second one, as `rowsToCellsHeatmap` makes them.
 */
internal class HeatmapBucketFields(
    rows: Frame,
    region: Region,
) {
    private val fields = rows.linkFields(region).drop(1).filter { it.field.column is Column.Numbers }

    /** Null if the bucket has no links, or if the dashboard hides its values in the tooltip. */
    fun pointOf(cell: HeatmapCell): DataPoint? {
        val bucket = fields[cell.row % fields.size]
        val row = cell.row / fields.size
        return if (bucket.isHiddenInTooltip) null else bucket.pointAt(row, bucket.shownAt(row))
    }
}
