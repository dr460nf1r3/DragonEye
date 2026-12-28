package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect

/** Draws nothing outside the [area]. */
internal inline fun DrawScope.clipRect(
    area: Rect,
    draw: DrawScope.() -> Unit,
) {
    clipRect(left = area.left, top = area.top, right = area.right, bottom = area.bottom) { draw() }
}
