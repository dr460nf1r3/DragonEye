package org.dr460nf1r3.dragoneye.core.chart.mark

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.format.hueOf
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/** Why a mark has its colour. [MarkColors] gives the colour itself, because only the theme knows it. */
@Immutable
@ConsistentCopyVisibility
public data class MarkColor internal constructor(
    internal val reason: ChartColor,
) {
    public companion object {
        /** A grey of the dashboard, or a colour that nobody chose. */
        public val Neutral: MarkColor = MarkColor(ChartColor.Meaning(Severity.NEUTRAL))

        /** The colour for a [share] of the way from the lowest to the highest value of a [ramp]. */
        public fun onRamp(
            ramp: MarkRamp,
            share: Float,
        ): MarkColor = MarkColor(ChartColor.Ramp(style = ramp.style, share = share.toDouble()))

        /** The hue of a colour of the dashboard, for example `dark-red` or `#73BF69`. */
        public fun named(color: String): MarkColor = hueOf(color)?.let { MarkColor(ChartColor.Hue(it)) } ?: Neutral
    }
}
