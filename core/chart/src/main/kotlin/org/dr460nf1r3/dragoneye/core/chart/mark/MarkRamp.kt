package org.dr460nf1r3.dragoneye.core.chart.mark

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.chart.format.RampStyle
import org.dr460nf1r3.dragoneye.core.chart.format.rampStyleOf

/** The colours for values from 0 to 1 in a drawing that is only areas. [MarkColors.areaOf] gives them. */
@Immutable
@ConsistentCopyVisibility
public data class MarkRamp internal constructor(
    internal val style: RampStyle,
) {
    public companion object {
        /** Null for a [mode] that is no continuous colour mode of Grafana. */
        public fun named(mode: String?): MarkRamp? = mode?.let(::rampStyleOf)?.let(::MarkRamp)
    }
}
