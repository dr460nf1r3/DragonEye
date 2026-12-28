package org.dr460nf1r3.dragoneye.core.chart.panel

import org.dr460nf1r3.dragoneye.core.chart.math.ViewReach

/** The horizontal axis of a zoomable chart. All ways to operate the chart change its [window]. */
internal interface ViewAxis {
    val window: LongRange
    val reach: ViewReach

    /** Another axis has numbers or categories, so its texts do not speak of time. */
    val isTime: Boolean

    fun show(window: LongRange)

    fun textOf(place: Long): String
}
