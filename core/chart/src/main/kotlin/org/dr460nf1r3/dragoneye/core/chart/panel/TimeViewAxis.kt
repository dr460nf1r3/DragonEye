package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.dateTimeText
import org.dr460nf1r3.dragoneye.core.chart.math.TIME_REACH
import org.dr460nf1r3.dragoneye.core.chart.math.ViewReach
import org.dr460nf1r3.dragoneye.core.chart.math.toTimeRange
import org.dr460nf1r3.dragoneye.core.chart.math.toWindow
import org.dr460nf1r3.dragoneye.core.model.TimeRange

private data class TimeViewAxis(
    private val given: LongRange,
    private val unanswered: UnansweredWindows,
    private val onViewportChange: (TimeRange) -> Unit,
    private val region: Region,
) : ViewAxis {
    override val window: LongRange get() = unanswered.newest(given)
    override val reach: ViewReach get() = TIME_REACH
    override val isTime: Boolean get() = true

    override fun show(window: LongRange) {
        unanswered.add(given, window)
        onViewportChange(window.toTimeRange())
    }

    override fun textOf(place: Long): String = dateTimeText(place, region)
}

/**
 * The time of the dashboard. The caller of the chart keeps the [viewport], but a gesture does not wait for its answer:
 * the axis shows the newest window at once, until the caller has it too or gives another one.
 */
@Composable
internal fun rememberTimeViewAxis(
    viewport: TimeRange,
    onViewportChange: (TimeRange) -> Unit,
    region: Region,
): ViewAxis {
    val given = viewport.toWindow()
    val unanswered = remember { UnansweredWindows() }
    SideEffect { unanswered.answer(given) }
    return TimeViewAxis(
        given = given,
        unanswered = unanswered,
        onViewportChange = onViewportChange,
        region = region,
    )
}
