package org.dr460nf1r3.dragoneye.feature.dashboards.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private val LEAST = 200.dp
private val MOST = 400.dp

/**
 * Two buttons with the same height, of which each can be absent. The [main] one gets the width that the [side] one
 * leaves, up to a limit for a wide window. If this is too little for its text, for example with a large font, the
 * buttons are below each other.
 */
@Composable
internal fun ButtonPair(
    main: @Composable () -> Unit,
    side: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val space = MaterialTheme.spacing.chipGap
    Layout(contents = listOf(main, side), modifier = modifier.fillMaxWidth()) { (mains, sides), constraints ->
        val first = mains.firstOrNull()
        val second = sides.firstOrNull()
        val gap = if (first == null || second == null) 0 else space.roundToPx()
        val line = constraints.maxWidth
        val most = (MOST * fontScale).roundToPx().coerceAtMost(line)
        val sideWidth = second.naturalWidth()
        val rest = line - gap - sideWidth
        val isOneLine = rest >= first.naturalWidth().coerceAtMost((LEAST * fontScale).roundToPx())
        val (firstWidth, secondWidth) = if (isOneLine) rest.coerceAtMost(most) to sideWidth else most to most
        val height = first.heightAt(firstWidth).coerceAtLeast(second.heightAt(secondWidth))
        val start = first?.measure(Constraints.fixed(firstWidth, height))
        val end = second?.measure(Constraints.fixed(secondWidth, height))
        layout(width = line, height = if (isOneLine) height else height * 2 + gap) {
            start?.placeRelative(x = 0, y = 0)
            if (isOneLine) {
                end?.placeRelative(x = (start?.width ?: 0) + gap, y = 0)
            } else {
                end?.placeRelative(x = 0, y = height + gap)
            }
        }
    }
}

private fun Measurable?.naturalWidth(): Int = this?.maxIntrinsicWidth(Constraints.Infinity) ?: 0

private fun Measurable?.heightAt(width: Int): Int = this?.maxIntrinsicHeight(width) ?: 0
