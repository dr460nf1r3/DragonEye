package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.text.TextLayoutResult

private const val MAX_TRIES = 5

/**
 * The labels that are for a distance. The length of a label can depend on this distance, so a longer label needs
 * another try.
 */
internal fun <T> PlotText.fittingLabels(
    labelsFor: (distance: Float) -> List<Pair<T, TextLayoutResult>>,
): List<Pair<T, TextLayoutResult>> {
    val gap = pixels(LABEL_DISTANCE)
    val tries =
        generateSequence(gap to labelsFor(gap)) { (distance, labels) ->
            val needed = (labels.maxOfOrNull { (_, label) -> label.size.width } ?: 0) + gap
            if (needed <= distance) null else needed to labelsFor(needed)
        }
    return tries.take(MAX_TRIES).last().second
}
