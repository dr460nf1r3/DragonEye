package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult

/** A bar with everything that its drawing needs. An animation draws a bar many times, but this is made once. */
internal data class PaintedBar(
    val area: Path,
    val line: Path,
    val stroke: Stroke,
    val color: Color,
    val opacity: Float,
    val label: Label?,
    val state: State?,
    /** The areas of the texts and marks that are not on the bar, where a line would make them hard to read. */
    val outside: List<Rect>,
) {
    data class State(
        val mark: StateMark,
        val color: Color,
    )

    data class Label(
        val text: TextLayoutResult,
        val place: Offset,
        val color: Color,
    )
}
