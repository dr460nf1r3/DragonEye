package org.dr460nf1r3.dragoneye.core.look

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin

private const val LARGEST_TURN = PI / 12
private const val SMALLEST_DISTANCE = PI / 10
private const val FULL_TURN = 2 * PI

/**
 * Turns the hue half of the way to the hue of the [anchor], but at most 15 degrees, so a colour with a fixed meaning
 * fits to the palette and keeps the meaning. Material has the same rule. Oklab keeps the lightness, and thus the
 * contrast.
 */
internal fun Color.harmonizedWith(anchor: Color): Color {
    val distance = hueDistanceTo(anchor)
    return turnedBy(sign(distance) * min(a = abs(distance) / 2, b = LARGEST_TURN))
}

/** Turns the hue away from the hue of the [anchor] until 18 degrees are between them. */
internal fun Color.keptApartFrom(anchor: Color): Color {
    val distance = hueDistanceTo(anchor)
    val missing = (SMALLEST_DISTANCE - abs(distance)).coerceAtLeast(0.0)
    return turnedBy(if (distance > 0) -missing else missing)
}

private fun Color.hueDistanceTo(other: Color): Double = (other.hue() - hue()).toShortestTurn()

private fun Color.hue(): Double {
    val (_, a, b) = convert(ColorSpaces.Oklab)
    return atan2(y = b.toDouble(), x = a.toDouble())
}

private fun Color.turnedBy(angle: Double): Color {
    val (lightness, a, b) = convert(ColorSpaces.Oklab)
    val chroma = hypot(x = a.toDouble(), y = b.toDouble())
    val hue = hue() + angle
    return Color(
        red = lightness,
        green = (chroma * cos(hue)).toFloat(),
        blue = (chroma * sin(hue)).toFloat(),
        colorSpace = ColorSpaces.Oklab,
    ).convert(ColorSpaces.Srgb)
}

private fun Double.toShortestTurn(): Double =
    when {
        this > PI -> this - FULL_TURN
        this < -PI -> this + FULL_TURN
        else -> this
    }
