package org.dr460nf1r3.dragoneye.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private const val LUMINANCE_OFFSET = 0.05f

/** The contrast of two colours as the accessibility guidelines define it, from 1 to 21. */
public fun contrastRatio(
    first: Color,
    second: Color,
): Float {
    val one = first.luminance()
    val other = second.luminance()
    val darker = minOf(a = one, b = other)
    val lighter = maxOf(a = one, b = other)
    return (lighter + LUMINANCE_OFFSET) / (darker + LUMINANCE_OFFSET)
}
