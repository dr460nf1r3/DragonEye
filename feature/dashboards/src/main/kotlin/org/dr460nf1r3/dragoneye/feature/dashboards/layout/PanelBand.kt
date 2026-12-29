package org.dr460nf1r3.dragoneye.feature.dashboards.layout

import androidx.compose.runtime.Immutable

/** Panels that are next to each other. The list of the dashboard only composes the bands that are visible. */
@Immutable
internal data class PanelBand(
    val columns: Int,
    val panels: List<PlacedPanel>,
    /** The panels are low cards with one number each. */
    val hasOnlyNumbers: Boolean = false,
) {
    val height: Int = panels.maxOf { it.y + it.height }
}
