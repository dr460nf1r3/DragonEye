package org.dr460nf1r3.dragoneye.core.dashboard.model

import org.dr460nf1r3.dragoneye.core.model.TimeRange

/** The queries of one panel, with all variables replaced in the expressions. */
public data class PanelRequest(
    val targets: List<Target>,
    val range: TimeRange,
    val intervalMilliseconds: Long,
    val maxDataPoints: Int,
)
