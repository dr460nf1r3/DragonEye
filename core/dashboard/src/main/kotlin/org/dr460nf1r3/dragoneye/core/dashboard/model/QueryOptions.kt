package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The query options of a panel. Null means that the panel does not set the option. */
@Serializable
public data class QueryOptions(
    val maxDataPoints: Int?,
    val minInterval: String?,
    val relativeTime: String?,
    val timeShift: String?,
)
