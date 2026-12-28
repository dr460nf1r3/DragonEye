package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.SubcomposeMeasureScope
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.Constraints
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.dashboards.R

private enum class Slot { SIZE_OF_MORE, MORE }

/** As many of the [lines] as the panel has space for, and the number of the others. The dashboard scrolls, not they. */
@Composable
internal fun <T : ListingLine> FittingLines(
    lines: ListingLines<T>,
    modifier: Modifier = Modifier,
    line: @Composable (T) -> Unit,
) {
    SubcomposeLayout(modifier) { constraints ->
        val space = constraints.maxHeight
        val free = Constraints(minWidth = constraints.maxWidth, maxWidth = constraints.maxWidth)
        val sizeOfMore = measured(Slot.SIZE_OF_MORE, free) { MoreLines(lines.values.size) }.height
        val measured = linesIn(space = space, lines = lines, constraints = free, line = line)
        val shown = lines.fittingIn(space = space, heights = measured.map { it.height }, more = sizeOfMore)
        val hidden = lines.hiddenAfter(shown)
        val visible =
            measured.take(shown) +
                if (hidden > 0) listOf(measured(Slot.MORE, free) { MoreLines(hidden) }) else emptyList()
        val height = visible.sumOf { it.height }.coerceIn(constraints.minHeight..space)
        layout(width = constraints.maxWidth, height = height) {
            var top = 0
            visible.forEach { placeable ->
                placeable.placeRelative(x = 0, y = top)
                top += placeable.height
            }
        }
    }
}

// A list can have thousands of lines, so the first one that does not fit is the last one that is measured.
private fun <T : ListingLine> SubcomposeMeasureScope.linesIn(
    space: Int,
    lines: ListingLines<T>,
    constraints: Constraints,
    line: @Composable (T) -> Unit,
): List<Placeable> {
    val measured = mutableListOf<Placeable>()
    var height = 0
    while (measured.size < lines.values.size && height <= space) {
        val next = lines.values[measured.size]
        val placeable = measured(measured.size, constraints) { line(next) }
        measured += placeable
        height += placeable.height
    }
    return measured
}

private fun SubcomposeMeasureScope.measured(
    slot: Any,
    constraints: Constraints,
    content: @Composable () -> Unit,
): Placeable = subcompose(slot, content).single().measure(constraints)

@Composable
private fun MoreLines(
    count: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = LocalResources.current.getQuantityString(R.plurals.dashboards_list_more, count, count),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth().padding(top = MaterialTheme.spacing.lineGap),
    )
}
