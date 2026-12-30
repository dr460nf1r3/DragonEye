package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform

/**
 * Draws a plot of the [frame] where it is in the [window]. A calculation of a large result needs longer than a frame,
 * and until its end the drawing before it follows the finger. A zoom stretches it for this time. The part above the
 * lower end of the plot stays between its sides, and the labels below it do not.
 */
internal fun Modifier.movedTo(
    window: LongRange,
    frame: PlotFrame,
): Modifier {
    val shown = frame.movedTo(window)
    return if (shown.window == frame.window) {
        this
    } else {
        drawWithContent {
            val area = frame.area
            clipRect(left = area.left, top = 0f, right = area.right, bottom = area.bottom) {
                this@drawWithContent.drawIn(shown, frame)
            }
            clipRect(left = -size.width, top = area.bottom, right = 2 * size.width, bottom = size.height) {
                this@drawWithContent.drawIn(shown, frame)
            }
        }
    }
}

private fun ContentDrawScope.drawIn(
    shown: PlotFrame,
    frame: PlotFrame,
) {
    val left = shown.xOf(frame.window.first)
    val scale = (shown.xOf(frame.window.last) - left) / frame.area.width
    withTransform({
        translate(left = left - frame.area.left * scale)
        scale(scaleX = scale, scaleY = 1f, pivot = Offset.Zero)
    }) { this@drawIn.drawContent() }
}
