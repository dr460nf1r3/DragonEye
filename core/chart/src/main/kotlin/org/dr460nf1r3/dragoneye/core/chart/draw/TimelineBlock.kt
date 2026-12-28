package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/** The place, the colours and the text of one state or sample. */
internal data class TimelineBlock(
    val area: Rect,
    val corner: CornerRadius,
    val fill: Color,
    val line: Line?,
    val textColor: Color,
    val content: BlockContent,
) {
    data class Line(
        val area: Rect,
        val color: Color,
        val stroke: Stroke,
    )

    data class Mark(
        val severity: Severity,
        val center: Offset,
        val diameter: Float,
    )

    data class Label(
        val text: TextLayoutResult,
        val place: Offset,
    )
}
