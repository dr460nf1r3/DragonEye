package org.dr460nf1r3.dragoneye.core.chart.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** From this number on, two series can have the same colour, so the lines also have dashes. */
internal const val SERIES_COLORS = 8

private const val FULL_CIRCLE = 360.0
private const val CHROMA = 0.13
private const val DARK_SURFACE = 0.5f

// Neighbours in this order are far apart, also for people who do not see all colours.
private val HUE_STEPS = listOf(0, 3, 6, 1, 4, 7, 2, 5)
private val ON_LIGHT = listOf(0.40, 0.59)
private val ON_DARK = listOf(0.62, 0.86)

/** Colours that tell series apart. They start at the hue of [primary], so they fit the theme. */
internal class SeriesPalette(
    primary: Color,
    surface: Color,
) {
    private val start = primary.oklchHue()
    private val lightness = if (surface.luminance() < DARK_SURFACE) ON_DARK else ON_LIGHT

    fun series(index: Int): Color {
        val step = HUE_STEPS[index.mod(SERIES_COLORS)]
        return color(lightness = lightness[index.mod(lightness.size)], hue = start + FULL_CIRCLE * step / SERIES_COLORS)
    }

    /** The colour for a [hue] of the dashboard, which is red at 0 degrees. */
    fun fixed(hue: Double): Color = color(lightness = lightness.average(), hue = oklchHueOf(hue))

    private fun color(
        lightness: Double,
        hue: Double,
    ): Color = oklch(lightness = lightness, chroma = CHROMA, hue = hue)
}
