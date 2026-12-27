package org.dr460nf1r3.dragoneye.core.dashboard.model

import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.ZoneId

/** The queries of one panel, with all variables replaced in the expressions. */
public data class PanelRequest(
    val targets: List<Target>,
    val range: TimeRange,
    val intervalMilliseconds: Long,
    val maxDataPoints: Int,
    /** Prometheus puts the steps of the query on the days of this zone. */
    val zone: ZoneId,
)
