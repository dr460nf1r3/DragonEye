package org.dr460nf1r3.dragoneye.core.diagram

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import java.time.ZoneId

/** What a dashboard gives to the picture of a [panel]. */
@Immutable
public data class DiagramInput(
    val panel: Panel,
    val data: PanelData,
    val zone: ZoneId,
    val files: PanelFiles,
)
