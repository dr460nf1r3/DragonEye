package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.text.TextLayoutResult
import org.dr460nf1r3.dragoneye.core.chart.data.BucketEdges
import kotlin.math.ceil

/** The limits between the buckets of a histogram. Where they do not fit, only some of them have a label. */
internal class BucketEdgeLabels(
    private val edges: BucketEdges,
) : PlaceLabels {
    override fun labelsOf(
        frame: PlotFrame,
        text: PlotText,
        width: Float,
    ): List<Pair<Float, TextLayoutResult>> {
        val labels = text.fittingLabels { distance -> labelsWith(distance, frame, text) }
        return labels.asSequence().map { (index, label) -> frame.xOf(edges.placeOf(index)) to label }.within(width)
    }

    // Only the labels that are visible are measured, because there can be very many edges.
    private fun labelsWith(
        distance: Float,
        frame: PlotFrame,
        text: PlotText,
    ): List<Pair<Int, TextLayoutResult>> {
        val bucket = (frame.xOf(edges.placeOf(1)) - frame.xOf(edges.placeOf(0))).coerceAtLeast(Float.MIN_VALUE)
        val stride =
            ceil(distance / bucket)
                .coerceIn(minimumValue = 1f, maximumValue = edges.count.coerceAtLeast(1).toFloat())
                .toInt()
        val visible = edges.indicesIn(frame.window)
        val first = (visible.first + stride - 1) / stride * stride
        return (first..visible.last step stride).map { it to text.measure(edges.textAt(it)) }
    }
}
