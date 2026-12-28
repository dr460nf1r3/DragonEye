package org.dr460nf1r3.dragoneye.core.transform.feature

/** What the axis of a heatmap shows in place of the numbers 0, 1, 2 and so on. */
public data class HeatmapBucketNames(
    val display: List<String>,
    /** The label that tells the buckets apart, for example `le`. */
    val labelName: String? = null,
    /** The value of this label for each bucket. */
    val labels: List<String>? = null,
    /** The lower limit of the first bucket, which no bucket names if the values are upper limits. */
    val lowest: String? = null,
)
