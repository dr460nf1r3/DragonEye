package org.dr460nf1r3.dragoneye.core.dashboard.model

import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.ZoneId

/** One panel with its data of the [range]. The [zone] is the one for the times in it. */
public data class PanelReading(
    val panel: Panel,
    val data: PanelData,
    val zone: ZoneId,
    val range: TimeRange,
)
