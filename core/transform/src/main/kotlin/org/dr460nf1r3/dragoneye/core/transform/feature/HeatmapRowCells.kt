package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/** The cells of a heatmap. The [names] are null if the vertical values are numbers of their own. */
public data class HeatmapRowCells(
    val frame: Frame,
    val names: HeatmapBucketNames?,
)
