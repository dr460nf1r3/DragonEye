package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.Serializable

/** The buckets of a heatmap that is calculated from values, as a dashboard has them. */
@Serializable
public data class HeatmapBuckets(
    val xBuckets: HeatmapAxis = HeatmapAxis(),
    val yBuckets: HeatmapAxis = HeatmapAxis(),
)
