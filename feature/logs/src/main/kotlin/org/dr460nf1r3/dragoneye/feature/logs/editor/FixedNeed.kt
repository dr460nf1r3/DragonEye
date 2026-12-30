package org.dr460nf1r3.dragoneye.feature.logs.editor

import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints

/**
 * The element asks for this [width] in pixels, whatever its content needs. A row that wraps decides by it if an element
 * with a weight has enough space on the line.
 */
internal data class FixedNeed(
    val width: Int,
) : LayoutModifier {
    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val content = measurable.measure(constraints)
        return layout(width = content.width, height = content.height) { content.placeRelative(x = 0, y = 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurable: IntrinsicMeasurable,
        height: Int,
    ): Int = width
}
