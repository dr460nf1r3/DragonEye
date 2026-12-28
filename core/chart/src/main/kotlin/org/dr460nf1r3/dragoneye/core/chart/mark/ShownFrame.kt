package org.dr460nf1r3.dragoneye.core.chart.mark

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/** A [frame] can have no fields, which is not the same as no frame. */
@Immutable
public data class ShownFrame(
    public val frame: Frame,
    public val fields: List<ShownField>,
)
