package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.text.TextLayoutResult

/** The labels of a horizontal axis with the middle of each one. A label does not go over the [width] of the panel. */
internal fun interface PlaceLabels {
    fun labelsOf(
        frame: PlotFrame,
        text: PlotText,
        width: Float,
    ): List<Pair<Float, TextLayoutResult>>
}

/** The panel would cut a label outside its [width]. */
internal fun Sequence<Pair<Float, TextLayoutResult>>.within(width: Float): List<Pair<Float, TextLayoutResult>> =
    filter { (middle, label) -> middle + label.size.width / 2 <= width }
        .filter { (middle, label) -> middle >= label.size.width / 2 }
        .toList()
