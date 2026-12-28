package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.outline

// A path is only scaled when it is drawn, so each shape exists once.
private val OUTLINES = Severity.entries.associateWith { it.outline(Size(width = 1f, height = 1f)) }

internal fun DrawScope.drawStateMark(
    mark: StateMark,
    color: Color,
) = drawSeverityMark(severity = mark.severity, color = color, center = mark.center, diameter = mark.diameter)

/** Each meaning has its own shape, so it is visible without its colour. */
internal fun DrawScope.drawSeverityMark(
    severity: Severity,
    color: Color,
    center: Offset,
    diameter: Float,
) {
    withTransform({
        translate(left = center.x - diameter / 2, top = center.y - diameter / 2)
        scale(scaleX = diameter, scaleY = diameter, pivot = Offset.Zero)
    }) {
        drawPath(OUTLINES.getValue(severity), color)
    }
}

internal fun DrawScope.drawCentered(
    outline: Path,
    color: Color,
    center: Offset,
    diameter: Float,
) = translate(left = center.x - diameter / 2, top = center.y - diameter / 2) { drawPath(outline, color) }
