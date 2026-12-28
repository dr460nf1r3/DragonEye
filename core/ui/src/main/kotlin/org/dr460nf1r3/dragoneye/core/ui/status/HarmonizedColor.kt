package org.dr460nf1r3.dragoneye.core.ui.status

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
private const val FULL_TURN = 2 * PI

/**
 * Turns the hue half of the way to the hue of the [anchor], but at most 15 degrees, so a colour with a fixed meaning
 * fits to the palette and keeps the meaning. Material has the same rule. Oklab keeps the lightness, and thus the
 * contrast.
 */
internal fun Color.harmonizedWith(anchor: Color): Color {
    val (lightness, a, b) = convert(ColorSpaces.Oklab)
    val (_, anchorA, anchorB) = anchor.convert(ColorSpaces.Oklab)
    val hue = atan2(y = b.toDouble(), x = a.toDouble())
    val distance = (atan2(y = anchorB.toDouble(), x = anchorA.toDouble()) - hue).toShortestTurn()
    val turned = hue + sign(distance) * min(a = abs(distance) / 2, b = LARGEST_TURN)
    val chroma = hypot(x = a.toDouble(), y = b.toDouble())
    return Color(
        red = lightness,
        green = (chroma * cos(turned)).toFloat(),
        blue = (chroma * sin(turned)).toFloat(),
        colorSpace = ColorSpaces.Oklab,
    ).convert(ColorSpaces.Srgb)
}

private fun Double.toShortestTurn(): Double =
    when {
        this > PI -> this - FULL_TURN
        this < -PI -> this + FULL_TURN
        else -> this
    }
