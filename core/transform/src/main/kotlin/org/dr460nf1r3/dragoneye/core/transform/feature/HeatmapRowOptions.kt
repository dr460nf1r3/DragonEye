package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale

/** How a heatmap panel shows a frame that already has buckets. */
public data class HeatmapRowOptions(
    val layout: HeatmapCellLayout = HeatmapCellLayout.AUTO,
    /** With a scale, the buckets are at their numbers. Without one, they are at 0, 1, 2 and so on. */
    val scale: Scale? = null,
    val valueName: String? = null,
    /** Writes a limit with the unit and the decimals of the panel. Without it, a name stays as the source gives it. */
    val format: ((Double) -> String)? = null,
)
