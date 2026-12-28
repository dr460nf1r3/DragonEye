package org.dr460nf1r3.dragoneye.core.chart.event

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import java.time.Instant

/**
 * What a chart does with its events. The [onAdd] gets the time for a new annotation, and an end if the user marked a
 * range. It is null if the user cannot add one, and a hold then only moves the cursor.
 */
@Immutable
public data class EventActions(
    val onShow: (List<ChartEvent>) -> Unit,
    val onAdd: ((start: Instant, end: Instant?) -> Unit)? = null,
)
