package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * Buttons of the same size that fill the line together. If one of the labels does not fit next to the others, for
 * example with a large font, the buttons are below each other. A single button keeps its own width in the middle.
 */
@Composable
public fun EqualButtons(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val space = MaterialTheme.spacing.chipGap
    Layout(content = { VisibleSizes(content) }, modifier = modifier.fillMaxWidth()) { measurables, constraints ->
        val line = constraints.maxWidth
        val gap = space.roundToPx()
        val gaps = gap * (measurables.size - 1).coerceAtLeast(0)
        val widest = measurables.maxOfOrNull { it.maxIntrinsicWidth(Constraints.Infinity) } ?: 0
        val isOneLine = widest * measurables.size + gaps <= line
        val width =
            when {
                measurables.size <= 1 -> widest.coerceAtMost(line)
                isOneLine -> (line - gaps) / measurables.size
                else -> line
            }
        val height = measurables.maxOfOrNull { it.maxIntrinsicHeight(width) } ?: 0
        val buttons = measurables.map { it.measure(Constraints.fixed(width, height)) }
        val lines = if (isOneLine) 1 else buttons.size
        layout(width = line, height = height * lines + gap * (lines - 1)) {
            val start = if (buttons.size == 1) (line - width) / 2 else 0
            buttons.forEachIndexed { index, button ->
                if (isOneLine) {
                    button.placeRelative(x = start + index * (width + gap), y = 0)
                } else {
                    button.placeRelative(x = start, y = index * (height + gap))
                }
            }
        }
    }
}
