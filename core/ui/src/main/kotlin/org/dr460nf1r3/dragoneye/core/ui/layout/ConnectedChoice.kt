package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** The least height of a [ConnectedChoice], also for another button in the same row. */
public val ConnectedButtonHeight: Dp = 48.dp

/**
 * Connected buttons for one value of a few, or none if [chosen] is null. A tap on the chosen button calls [onChoose]
 * too. They wrap, because a menu for the last buttons would hide the chosen one with a large font.
 *
 * With [isFilled] they share the width, for a choice that has no other button next to it.
 */
@Composable
public fun <T> ConnectedChoice(
    options: Iterable<T>,
    chosen: T?,
    onChoose: (T) -> Unit,
    modifier: Modifier = Modifier,
    isFilled: Boolean = false,
    isEnabled: (T) -> Boolean = { true },
    label: @Composable (T) -> String,
) {
    val spacing = MaterialTheme.spacing
    ConnectedLines(isFilled, modifier.selectableGroup()) {
        options.forEachIndexed { index, option ->
            ToggleButton(
                checked = option == chosen,
                onCheckedChange = { onChoose(option) },
                enabled = isEnabled(option),
                shapes = connectedShapes(index, options.count()),
                colors = choiceColors(),
                contentPadding = PaddingValues(horizontal = spacing.chipPadding, vertical = spacing.itemGap),
                modifier =
                    Modifier
                        .sizeIn(minWidth = ConnectedButtonHeight, minHeight = ConnectedButtonHeight)
                        .semantics {
                            role = Role.RadioButton
                            selected = option == chosen
                        },
            ) {
                Text(label(option))
            }
        }
    }
}

/** The usual colour of a button that is not chosen is the one of a card, and nearly the one of a sheet. */
@Composable
internal fun choiceColors(): ToggleButtonColors =
    ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest)

// Equal widths would break a long label next to a short one, so the buttons only share the space that is left.
@Composable
private fun ConnectedLines(
    isFilled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val gap = ButtonGroupDefaults.ConnectedSpaceBetween.roundToPx()
        val widths = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity).coerceAtMost(constraints.maxWidth) }
        val lines = wrappedIndices(widths, gap = gap, space = constraints.maxWidth)
        val placed =
            lines.map { line ->
                val rest = constraints.maxWidth - line.sumOf { widths[it] } - gap * (line.size - 1)
                val height = line.maxOf { measurables[it].maxIntrinsicHeight(widths[it]) }
                line.mapIndexed { position, index ->
                    val extra = if (isFilled) rest.shareOf(position, line.size) else 0
                    measurables[index].measure(Constraints.fixed(widths[index] + extra, height))
                }
            }
        val width = placed.maxOfOrNull { line -> line.sumOf { it.width } + gap * (line.size - 1) } ?: 0
        val height = placed.sumOf { it.first().height } + gap * (placed.size - 1).coerceAtLeast(0)
        layout(width = constraints.constrainWidth(width), height = constraints.constrainHeight(height)) {
            var y = 0
            placed.forEach { line ->
                var x = 0
                line.forEach { button ->
                    button.placeRelative(x, y)
                    x += button.width + gap
                }
                y += line.first().height + gap
            }
        }
    }
}

private fun wrappedIndices(
    widths: List<Int>,
    gap: Int,
    space: Int,
): List<List<Int>> {
    val lines = mutableListOf<MutableList<Int>>()
    var used = 0
    widths.forEachIndexed { index, width ->
        if (lines.isEmpty() || used + gap + width > space) {
            lines += mutableListOf(index)
            used = width
        } else {
            lines.last() += index
            used += gap + width
        }
    }
    return lines
}

// The parts differ by one pixel at most, and their sum is exactly the whole.
private fun Int.shareOf(
    position: Int,
    count: Int,
): Int = this * (position + 1) / count - this * position / count

@Composable
private fun connectedShapes(
    index: Int,
    count: Int,
): ToggleButtonShapes =
    when (index) {
        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
        count - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
    }
