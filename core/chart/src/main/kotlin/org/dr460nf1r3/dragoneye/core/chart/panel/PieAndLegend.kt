package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

// Below this width a legend at the side would make the pie smaller than one below it.
private val SIDE_LEGEND_WIDTH = 480.dp

/**
 * The [legend] is at the side if there is space for it. Otherwise it is below the [pie] and has at most the
 * [legendShare] of the height. It is one layout, so that a turn of the phone keeps the place in the list.
 */
@Composable
internal fun PieAndLegend(
    legendShare: Float,
    pie: @Composable () -> Unit,
    legend: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val space = MaterialTheme.spacing.itemGap
    Layout(contents = listOf(pie, legend ?: {}), modifier = modifier) { (pieContent, legendContent), limits ->
        val places =
            PiePlaces(
                size = IntSize(width = limits.maxWidth, height = limits.maxHeight),
                gap = space.roundToPx(),
                isAtSide = limits.maxWidth >= SIDE_LEGEND_WIDTH.roundToPx(),
            )
        val rows = legendContent.map { it.measure(places.legendLimits(legendShare)) }
        val slices = pieContent.map { it.measure(places.pieLimits(legendHeight = rows.firstOrNull()?.height)) }
        layout(width = places.size.width, height = places.size.height) {
            slices.forEach { it.placeRelative(IntOffset.Zero) }
            rows.forEach { it.placeRelative(places.legendPlace(it.height)) }
        }
    }
}

private class PiePlaces(
    val size: IntSize,
    private val gap: Int,
    private val isAtSide: Boolean,
) {
    private val half = (size.width - gap) / 2

    fun legendLimits(share: Float): Constraints =
        if (isAtSide) {
            Constraints(minWidth = half, maxWidth = half, maxHeight = size.height)
        } else {
            Constraints(minWidth = size.width, maxWidth = size.width, maxHeight = (size.height * share).toInt())
        }

    fun pieLimits(legendHeight: Int?): Constraints =
        when {
            legendHeight == null -> Constraints.fixed(width = size.width, height = size.height)
            isAtSide -> Constraints.fixed(width = half, height = size.height)
            else -> Constraints.fixed(width = size.width, height = (size.height - gap - legendHeight).coerceAtLeast(0))
        }

    fun legendPlace(height: Int): IntOffset =
        if (isAtSide) {
            IntOffset(x = half + gap, y = (size.height - height) / 2)
        } else {
            IntOffset(x = 0, y = size.height - height)
        }
}
