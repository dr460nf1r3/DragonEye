package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.text.TextLayoutResult
import org.dr460nf1r3.dragoneye.core.chart.math.CategoryPlaces
import kotlin.math.ceil

// In heights of a line, so that a larger text gets more space. The cursor shows all of a name that is cut.
private const val LONGEST_NAME = 6

/** The [names] of the categories. Where they do not fit, only each second or third one has a label, and so on. */
internal class CategoryPlaceLabels(
    private val places: CategoryPlaces,
    private val names: List<String>,
) : PlaceLabels {
    override fun labelsOf(
        frame: PlotFrame,
        text: PlotText,
        width: Float,
    ): List<Pair<Float, TextLayoutResult>> {
        val visible = places.indicesIn(frame.window)
        val labels = visible.map { text.measure(names[it], maxWidth = LONGEST_NAME * text.lineHeight) }
        val needed = (labels.maxOfOrNull { it.size.width } ?: 0) + text.pixels(LABEL_DISTANCE)
        val available = frame.xOf(places.width) - frame.xOf(0)
        val stride = ceil(needed / available).toInt().coerceAtLeast(1)
        return visible
            .asSequence()
            .zip(labels.asSequence())
            .filter { (index, _) -> index % stride == 0 }
            .map { (index, label) -> frame.xOf(places.placeOf(index)) to label }
            .within(width)
    }
}
