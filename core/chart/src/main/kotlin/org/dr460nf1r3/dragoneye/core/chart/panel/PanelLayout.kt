package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp

/** The [height] in a list, where the panel could be as high as it wants. A fixed height of the parent wins. */
internal fun Modifier.heightInList(height: Dp): Modifier =
    layout { measurable, constraints ->
        val bounded =
            if (constraints.hasBoundedHeight) {
                constraints
            } else {
                val pixels = height.roundToPx().coerceAtLeast(constraints.minHeight)
                constraints.copy(minHeight = pixels, maxHeight = pixels)
            }
        val placeable = measurable.measure(bounded)
        layout(width = placeable.width, height = placeable.height) { placeable.place(x = 0, y = 0) }
    }

/** At most the [share] of the height that the parent has left. */
internal fun Modifier.heightAtMost(share: Float): Modifier =
    layout { measurable, constraints ->
        val limit = if (constraints.hasBoundedHeight) (constraints.maxHeight * share).toInt() else constraints.maxHeight
        val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = limit))
        layout(width = placeable.width, height = placeable.height) { placeable.place(x = 0, y = 0) }
    }
