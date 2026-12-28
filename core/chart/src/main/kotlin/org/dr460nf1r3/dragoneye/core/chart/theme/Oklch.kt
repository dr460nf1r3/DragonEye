package org.dr460nf1r3.dragoneye.core.chart.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** The colour with this [lightness] and [chroma]. Equal steps look equal for each [hue], which is in degrees. */
internal fun oklch(
    lightness: Double,
    chroma: Double,
    hue: Double,
): Color {
    val angle = Math.toRadians(hue)
    val color =
        Color.Black.convert(ColorSpaces.Oklab).copy(
            red = lightness.toFloat(),
            green = (chroma * cos(angle)).toFloat(),
            blue = (chroma * sin(angle)).toFloat(),
        )
    return color.convert(ColorSpaces.Srgb)
}

// The channels of this colour space are the lightness, the part of green and red, and the part of blue and yellow.
internal fun Color.oklchHue(): Double {
    val (_, greenRed, blueYellow) = convert(ColorSpaces.Oklab)
    return Math.toDegrees(atan2(y = blueYellow, x = greenRed).toDouble())
}

/** The same hue for a [hue] of the dashboard, which is red at 0 degrees. */
internal fun oklchHueOf(hue: Double): Double = Color.hsv(hue.toFloat(), saturation = 1f, value = 1f).oklchHue()
