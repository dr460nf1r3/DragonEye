package org.dr460nf1r3.dragoneye.core.diagram.trace

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

// A panel of a dashboard is not higher than this many rows.
private const val MOST_ROWS = 40

/** The first spans that have space, without gestures. */
@Composable
internal fun SmallTrace(
    scene: TraceScene,
    modifier: Modifier = Modifier,
) {
    val spacing = MaterialTheme.spacing
    Layout(
        content = {
            scene.trace.rows.take(MOST_ROWS).forEach { row ->
                SpanItem(
                    scene = scene,
                    row = row,
                    modifier =
                        Modifier.padding(
                            start = spacing.itemGap * row.depth.coerceAtMost(MOST_STEPS),
                            bottom = spacing.itemGap,
                        ),
                )
            }
        },
        modifier = modifier,
    ) { items, constraints ->
        val shown = items.map { it.measure(constraints.copy(minHeight = 0)) }
        layout(width = constraints.maxWidth, height = constraints.maxHeight) {
            var top = 0
            for (item in shown) {
                if (top + item.height > constraints.maxHeight) break
                item.place(x = 0, y = top)
                top += item.height
            }
        }
    }
}
