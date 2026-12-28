package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

private const val DEFAULT_COUNT = 30

/** How many values are in each bucket. Without a [bucketSize], the values and the [bucketCount] decide it. */
@Serializable
public data class HistogramContent(
    val legend: LegendOptions,
    val bucketCount: Int = DEFAULT_COUNT,
    val bucketSize: Double? = null,
    val bucketOffset: Double = 0.0,
    /** All series give one count. */
    val isCombined: Boolean = false,
) : PanelContent.Plot
