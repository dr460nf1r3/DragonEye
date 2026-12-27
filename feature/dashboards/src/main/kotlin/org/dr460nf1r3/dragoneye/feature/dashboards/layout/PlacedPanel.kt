package org.dr460nf1r3.dragoneye.feature.dashboards.layout

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel

/** The place in the band. The heights are in units of the grid of Grafana. */
@Immutable
internal data class PlacedPanel(
    val panel: Panel,
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
)
