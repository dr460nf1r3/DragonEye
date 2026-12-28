package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.event.times
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

private const val POINT_SHARE = 0.02
private val BUTTON_HEIGHT = 48.dp

/** The [title] and the button for a marked range. The row always has the height of the button, so the plot stays. */
@Composable
internal fun LegendHeading(
    events: EventControl,
    modifier: Modifier = Modifier,
    title: @Composable (Modifier) -> Unit,
) {
    val height = if (events.isAddingAllowed) BUTTON_HEIGHT else Dp.Unspecified
    Row(modifier.fillMaxWidth().heightIn(min = height), verticalAlignment = Alignment.CenterVertically) {
        title(Modifier.weight(1f))
        events.range?.let { range ->
            FilledTonalButton(onClick = { events.add(range) }, contentPadding = ButtonDefaults.SmallContentPadding) {
                Text(stringResource(R.string.chart_add_annotation))
            }
        }
    }
}

/** What happened at the [cursor]. A point in time can be a little beside it. */
internal fun ChartView.eventsAt(
    cursor: Long?,
    window: LongRange,
): StableList<ChartEvent> {
    val distance = ((window.last - window.first) * POINT_SHARE).toLong()
    return StableList(
        events.filter { event ->
            val times = event.times
            val slack = if (times.first == times.last) distance else 0
            cursor != null && cursor in times.first - slack..times.last + slack
        },
    )
}
