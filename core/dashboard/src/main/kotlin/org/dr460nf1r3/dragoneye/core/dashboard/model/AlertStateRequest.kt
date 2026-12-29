package org.dr460nf1r3.dragoneye.core.dashboard.model

import org.dr460nf1r3.dragoneye.core.model.TimeRange
import kotlin.time.Duration

public data class AlertStateRequest(
    /** The Prometheus queries of each chart, with all variables replaced. */
    val expressions: Map<PanelKey, List<String>>,
    val range: TimeRange,
    /** The shortest time that the chart can show. */
    val resolution: Duration,
)
