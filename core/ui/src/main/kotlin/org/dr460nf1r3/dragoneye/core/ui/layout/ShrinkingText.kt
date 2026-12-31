package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp

internal val MinTextWidth = 48.dp
private val MaxTextWidth = 120.dp

/** A text says that it needs the width of its longest word, and then the pill would not get smaller. */
internal data object ShrinkingText : LayoutModifier {
    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val width = constraints.constrainWidth(MaxTextWidth.roundToPx())
        val text = measurable.measure(constraints.copy(maxWidth = width))
        return layout(width = text.width, height = text.height) { text.placeRelative(x = 0, y = 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurable: IntrinsicMeasurable,
        height: Int,
    ): Int = minOf(a = MinTextWidth.roundToPx(), b = measurable.maxIntrinsicWidth(height))
}
