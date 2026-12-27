package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Drawing
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Interpolation

/** Only series that look the same and share an axis are on top of each other. */
internal data class StackKey(
    val group: String?,
    val axis: AxisKey,
    val drawing: Drawing,
    val interpolation: Interpolation,
)
