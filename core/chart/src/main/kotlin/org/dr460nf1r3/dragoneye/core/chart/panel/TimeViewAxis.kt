package org.dr460nf1r3.dragoneye.core.chart.panel

import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.dateTimeText
import org.dr460nf1r3.dragoneye.core.chart.math.TIME_REACH
import org.dr460nf1r3.dragoneye.core.chart.math.ViewReach
import org.dr460nf1r3.dragoneye.core.chart.math.toTimeRange
import org.dr460nf1r3.dragoneye.core.chart.math.toWindow
import org.dr460nf1r3.dragoneye.core.model.TimeRange

/** The time of the dashboard, which the caller of the chart keeps. */
internal data class TimeViewAxis(
    private val viewport: TimeRange,
    private val onViewportChange: (TimeRange) -> Unit,
    private val region: Region,
) : ViewAxis {
    override val window: LongRange get() = viewport.toWindow()
    override val reach: ViewReach get() = TIME_REACH
    override val isTime: Boolean get() = true

    override fun show(window: LongRange) {
        onViewportChange(window.toTimeRange())
    }

    override fun textOf(place: Long): String = dateTimeText(place, region)
}
