package org.dr460nf1r3.dragoneye.core.chart.format

/**
 * How the colour of a value follows its place between the lowest and the highest one. A hue is in degrees, and red is
 * at 0. A hue that is null is grey.
 */
internal sealed interface RampStyle {
    /** The colour becomes stronger. */
    data class OneHue(
        val hue: Double?,
    ) : RampStyle

    /** The colour becomes stronger and also changes its hue. */
    data class TwoHues(
        val low: Double,
        val high: Double,
    ) : RampStyle

    /** The value in the middle is neutral, and the colour becomes stronger on both sides of it. */
    data class Diverging(
        val low: Double?,
        val high: Double?,
    ) : RampStyle
}
