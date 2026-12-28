package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp

private val OUTLINE = 2.dp

/** A bar in the pixels of its row, with its measured text. */
@Immutable
internal data class DrawnBar(
    val area: Rect,
    val color: Color,
    val label: Label? = null,
    val outline: Color = Color.Unspecified,
) {
    @Immutable
    data class Label(
        val text: TextLayoutResult,
        val corner: Offset,
        val color: Color,
    )
}

internal fun DrawScope.drawBar(bar: DrawnBar) {
    val area = bar.area
    val label = bar.label
    drawRect(color = bar.color, topLeft = area.topLeft, size = area.size)
    if (label != null) drawText(textLayoutResult = label.text, color = label.color, topLeft = label.corner)
    if (bar.outline.isSpecified) {
        val line = OUTLINE.toPx()
        drawRect(
            color = bar.outline,
            topLeft = area.topLeft + Offset(x = line / 2, y = line / 2),
            size = Size(width = (area.width - line).coerceAtLeast(line), height = area.height - line),
            style = Stroke(line),
        )
    }
}
