package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** A time series whose horizontal axis is a field with rising numbers. Without the [xField] it is the first one. */
@Serializable
public data class TrendContent(
    val legend: LegendOptions,
    val xField: String? = null,
) : PanelContent.Plot
