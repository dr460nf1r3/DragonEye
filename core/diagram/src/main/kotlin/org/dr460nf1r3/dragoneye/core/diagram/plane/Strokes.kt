package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.collection.MutableFloatObjectMap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke

private const val MOST_WIDTHS = 64

/** Keeps the strokes of a drawing. In units of the plane, the width of a thin line changes with the zoom. */
internal class Strokes(
    private val dashes: PathEffect? = null,
) {
    private val byWidth = MutableFloatObjectMap<Stroke>()

    fun withWidth(width: Float): Stroke {
        if (byWidth.size > MOST_WIDTHS) byWidth.clear()
        return byWidth.getOrPut(width) { Stroke(width = width, pathEffect = dashes) }
    }
}
