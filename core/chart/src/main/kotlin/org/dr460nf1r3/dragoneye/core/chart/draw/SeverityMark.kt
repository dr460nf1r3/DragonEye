package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.outline

/** Each meaning has its own shape, so it is visible without its colour. */
internal fun DrawScope.drawSeverityMark(
    severity: Severity,
    color: Color,
    center: Offset,
    diameter: Float,
) = drawCentered(
    outline = severity.outline(Size(width = diameter, height = diameter)),
    color = color,
    center = center,
    diameter = diameter,
)

internal fun DrawScope.drawCentered(
    outline: Path,
    color: Color,
    center: Offset,
    diameter: Float,
) = translate(left = center.x - diameter / 2, top = center.y - diameter / 2) { drawPath(outline, color) }
