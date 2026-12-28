package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Form

/**
 * The outline of a [form] that fills the [rect]. Ported from public/app/features/canvas/elements/cloud.tsx,
 * public/app/features/canvas/elements/parallelogram.tsx and public/app/features/canvas/elements/triangle.tsx of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun outlineOf(
    form: Form,
    rect: Rect,
    radius: Float,
): Path =
    when (form) {
        Form.RECTANGLE -> Path().apply { addRoundRect(RoundRect(rect, CornerRadius(radius))) }
        Form.ELLIPSE -> Path().apply { addOval(rect) }
        Form.TRIANGLE -> stretched("M0.5,0 1,1 0,1Z", UNIT, rect)
        Form.PARALLELOGRAM -> stretched("M0,1 0.2,0 1,0 0.8,1Z", UNIT, rect)
        Form.CLOUD -> stretched(CLOUD, CLOUD_SIZE, rect)
    }

private val UNIT = Size(width = 1f, height = 1f)
private val CLOUD_SIZE = Size(width = 110f, height = 70f)
private const val CLOUD =
    "M 23 13 C -1 13 -7 33 12.2 37 C -7 45.8 14.6 65 30.2 57 C 41 73 77 73 89 57 C 113 57 113 41 98 33 " +
        "C 113 17 89 1 68 9 C 53 -3 29 -3 23 13 Z"

private fun stretched(
    data: String,
    size: Size,
    rect: Rect,
): Path {
    val change = Matrix()
    change.translate(x = rect.left, y = rect.top)
    change.scale(x = rect.width / size.width, y = rect.height / size.height)
    return PathParser().parsePathString(data).toPath().apply { transform(change) }
}
