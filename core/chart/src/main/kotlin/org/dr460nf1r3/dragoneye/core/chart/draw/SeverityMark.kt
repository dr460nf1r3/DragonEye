package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.outline

/** The mark around a [center], to draw it more than once. */
internal fun Severity.shapeAt(
    center: Offset,
    diameter: Float,
): Path =
    outline(Size(width = diameter, height = diameter)).apply { translate(center - Offset(diameter / 2, diameter / 2)) }

/** Each meaning has its own shape, so it is visible without its colour. */
internal fun DrawScope.drawSeverityMark(
    severity: Severity,
    color: Color,
    center: Offset,
    diameter: Float,
) {
    val outline = severity.outline(Size(width = diameter, height = diameter))
    translate(left = center.x - diameter / 2, top = center.y - diameter / 2) { drawPath(outline, color) }
}
