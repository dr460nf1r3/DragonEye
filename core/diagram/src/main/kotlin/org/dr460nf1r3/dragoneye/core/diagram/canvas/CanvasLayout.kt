package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasPlace
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasPlace.Anchor
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// The grid of Grafana on a window of 1600 pixels: its margins, its gap, and the header and the border of a panel.
private const val GRID_WIDTH = 1600f - 2 * 16
private const val COLUMNS = 24
private const val ROW = 30f
private const val GAP = 8f
private const val HEADER = 32f
private const val BORDER = 2f

private const val SMALLEST = 10f
private const val PERCENT = 100f
private const val HALF_CIRCLE = 180f

/** The pixels that Grafana has for the content of a panel. */
internal fun panelSize(
    grid: GridPosition,
    hasTitle: Boolean,
): Size {
    val column = (GRID_WIDTH + GAP) / COLUMNS
    val header = if (hasTitle) HEADER else 0f
    return Size(
        width = (grid.width * column - GAP - BORDER).coerceAtLeast(SMALLEST),
        height = (grid.height * (ROW + GAP) - GAP - BORDER - header).coerceAtLeast(SMALLEST),
    )
}

/**
 * The element before its rotation. Ported from public/app/features/canvas/runtime/element.tsx of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
internal fun CanvasPlace.within(panel: Size): Rect {
    val (left, width) = horizontal.within(panel.width)
    val (top, height) = vertical.within(panel.height)
    return Rect(Offset(x = left, y = top), Size(width = width, height = height))
}

private fun CanvasPlace.Side.within(panel: Float): Pair<Float, Float> {
    val (first, space) =
        when (anchor) {
            Anchor.START -> start to length
            Anchor.END -> panel - end - length to length
            Anchor.BOTH -> start to panel - start - end
            Anchor.CENTER -> panel / 2 - start - length / 2 to length
            Anchor.SCALE -> start * panel / PERCENT to panel - (start + end) * panel / PERCENT
        }
    return first to space.coerceAtLeast(SMALLEST)
}

/** The smallest upright rectangle around an element that turned about its middle. */
internal fun Rect.turned(degrees: Float): Rect {
    if (degrees == 0f) return this
    val angle = degrees * PI.toFloat() / HALF_CIRCLE
    val halfWidth = (abs(width * cos(angle)) + abs(height * sin(angle))) / 2
    val halfHeight = (abs(width * sin(angle)) + abs(height * cos(angle))) / 2
    return Rect(
        left = center.x - halfWidth,
        top = center.y - halfHeight,
        right = center.x + halfWidth,
        bottom = center.y + halfHeight,
    )
}

/** Ported from public/app/plugins/panel/canvas/utils.ts of Grafana 13.4.0 (AGPL-3.0-only). */
internal fun Rect.pointAt(
    x: Float,
    y: Float,
): Offset = Offset(x = center.x + x * width / 2, y = center.y - y * height / 2)
