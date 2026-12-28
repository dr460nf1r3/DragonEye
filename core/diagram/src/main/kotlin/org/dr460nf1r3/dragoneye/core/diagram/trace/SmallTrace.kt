package org.dr460nf1r3.dragoneye.core.diagram.trace

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.chart.panel.FittingRows
import org.dr460nf1r3.dragoneye.core.chart.panel.MoreItems
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** The first spans that have space, without gestures, and how many errors the others have. */
@Composable
internal fun SmallTrace(
    scene: TraceScene,
    modifier: Modifier = Modifier,
) {
    val spacing = MaterialTheme.spacing
    val rows = scene.trace.rows
    FittingRows(
        count = rows.size,
        more = { shown ->
            val errors = scene.trace.errorsAfter(shown)
            MoreItems(count = rows.size - shown, worst = Severity.CRITICAL.takeIf { errors > 0 }, errors = errors)
        },
        modifier = modifier,
    ) { index ->
        val row = rows[index]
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
}
