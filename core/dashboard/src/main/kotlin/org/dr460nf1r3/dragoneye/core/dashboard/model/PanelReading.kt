package org.dr460nf1r3.dragoneye.core.dashboard.model

import java.time.ZoneId

/** One panel with its data. The [zone] is the one for the times in it. */
public data class PanelReading(
    val panel: Panel,
    val data: PanelData,
    val zone: ZoneId,
)
