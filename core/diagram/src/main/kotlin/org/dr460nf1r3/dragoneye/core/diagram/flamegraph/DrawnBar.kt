package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText

/** A bar in the pixels of its row, with its measured text. */
@Immutable
internal data class DrawnBar(
    val area: Rect,
    val color: Color,
    val label: Label? = null,
    val outline: Outline? = null,
) {
    @Immutable
    data class Label(
        val text: TextLayoutResult,
        val corner: Offset,
        val color: Color,
    )

    /** The line inside the edges of a selected bar. */
    @Immutable
    data class Outline(
        val color: Color,
        val style: Stroke,
    )
}

internal fun DrawScope.drawBar(bar: DrawnBar) {
    val area = bar.area
    val label = bar.label
    drawRect(color = bar.color, topLeft = area.topLeft, size = area.size)
    if (label != null) drawText(textLayoutResult = label.text, color = label.color, topLeft = label.corner)
    if (bar.outline != null) {
        val line = bar.outline.style.width
        drawRect(
            color = bar.outline.color,
            topLeft = area.topLeft + Offset(x = line / 2, y = line / 2),
            size = Size(width = (area.width - line).coerceAtLeast(line), height = area.height - line),
            style = bar.outline.style,
        )
    }
}
