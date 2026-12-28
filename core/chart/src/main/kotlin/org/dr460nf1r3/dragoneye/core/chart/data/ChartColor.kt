package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.RampStyle
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/** Why a mark has its colour. The theme decides how each reason looks. */
internal sealed interface ChartColor {
    /** The state that the colour stands for, or null if it only tells the marks apart. */
    val severity: Severity? get() = null

    /** One of the colours that tell series apart. */
    data class Slot(
        val index: Int,
    ) : ChartColor

    /** The hue that the dashboard gives a series, in degrees. */
    data class Hue(
        val degrees: Double,
    ) : ChartColor

    /** The place of a value on a ramp, from 0 to 1. */
    data class Ramp(
        val style: RampStyle,
        val share: Double,
    ) : ChartColor

    /** The colour of a series whose values have different ones, as long as no value is selected. */
    data object Several : ChartColor

    data class Meaning(
        override val severity: Severity,
    ) : ChartColor
}
