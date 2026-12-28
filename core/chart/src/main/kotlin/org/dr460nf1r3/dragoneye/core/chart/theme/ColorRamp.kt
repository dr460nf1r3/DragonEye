package org.dr460nf1r3.dragoneye.core.chart.theme

import androidx.compose.ui.graphics.Color
import org.dr460nf1r3.dragoneye.core.chart.format.RampStyle
import kotlin.math.abs
import kotlin.math.sqrt

private const val CHROMA = 0.13
private const val FAINT_CHROMA = 0.04
private const val HALF_CIRCLE = 180.0
private const val FULL_CIRCLE = 360.0

// The lightness of the faintest and of the strongest colour.
private val ON_LIGHT = 0.90 to 0.40
private val ON_DARK = 0.36 to 0.86

// The low end is fainter than the high one, so that both also differ for people who do not see their hues.
private const val LOW_END = 0.75

/**
 * The colours of a [style]. The [faintest] is the share of the way to the strongest colour at which it starts.
 * Only the lightness carries the order of the values, so it is visible without colour.
 */
internal class ColorRamp(
    private val style: RampStyle,
    isDark: Boolean,
    private val faintest: Double = 0.0,
) {
    private val ends = if (isDark) ON_DARK else ON_LIGHT

    /** The colour for a place between the lowest and the highest value, which are 0 and 1. */
    fun colorAt(share: Double): Color {
        val place = if (share.isNaN()) 0.0 else share.coerceIn(minimumValue = 0.0, maximumValue = 1.0)
        return when (style) {
            is RampStyle.OneHue -> color(strength = place, hue = style.hue?.let(::oklchHueOf), faint = FAINT_CHROMA)
            is RampStyle.TwoHues -> color(strength = place, hue = style.hueAt(place), faint = FAINT_CHROMA)
            is RampStyle.Diverging -> diverging(style, fromMiddle = place * 2 - 1)
        }
    }

    private fun diverging(
        style: RampStyle.Diverging,
        fromMiddle: Double,
    ): Color {
        val hue = if (fromMiddle < 0) style.low else style.high
        val strength = abs(fromMiddle) * if (fromMiddle < 0) LOW_END else 1.0
        return color(strength = strength, hue = hue?.let(::oklchHueOf), faint = 0.0)
    }

    private fun color(
        strength: Double,
        hue: Double?,
        faint: Double,
    ): Color {
        val (start, end) = ends
        val shown = between(start = faintest, end = 1.0, share = strength)
        return oklch(
            lightness = between(start = start, end = end, share = shown),
            chroma = if (hue == null) 0.0 else between(start = faint, end = CHROMA, share = sqrt(shown)),
            hue = hue ?: 0.0,
        )
    }
}

// The way with the smaller angle, so that no other hue is between two similar ones.
internal fun RampStyle.TwoHues.hueAt(share: Double): Double {
    val start = oklchHueOf(low)
    val angle = (oklchHueOf(high) - start + FULL_CIRCLE + HALF_CIRCLE) % FULL_CIRCLE - HALF_CIRCLE
    return start + angle * share
}

internal fun between(
    start: Double,
    end: Double,
    share: Double,
): Double = start + (end - start) * share
