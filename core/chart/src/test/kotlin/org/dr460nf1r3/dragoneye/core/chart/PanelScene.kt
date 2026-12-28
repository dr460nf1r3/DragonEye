package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData

internal data class PanelScene(
    val panel: Panel,
    val data: PanelData,
)
