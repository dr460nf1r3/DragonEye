package org.dr460nf1r3.dragoneye.core.transform.standard

private const val DEFAULT_COUNT = 30

/** How the buckets of a histogram are made. Without a size above 0, the values and the [bucketCount] decide it. */
public data class HistogramOptions(
    val bucketSize: Double? = null,
    val bucketOffset: Double = 0.0,
    val bucketCount: Int = DEFAULT_COUNT,
    /** All series give one count. */
    val isCombined: Boolean = false,
)
