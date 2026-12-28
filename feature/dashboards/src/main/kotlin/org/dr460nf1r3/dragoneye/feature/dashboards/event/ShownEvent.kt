package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent

@Immutable
internal data class ShownEvent(
    val event: ChartEvent,
    val isEditable: Boolean = false,
    val isDeletable: Boolean = false,
)
