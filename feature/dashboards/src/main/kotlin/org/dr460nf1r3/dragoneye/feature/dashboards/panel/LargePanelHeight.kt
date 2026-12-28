package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData

private val VALUE_HEIGHT = 240.dp
private val GAUGE_HEIGHT = 320.dp
private val BAR_HEIGHT = 72.dp
private val STANDING_BAR_HEIGHT = 320.dp
private val AXIS_AND_LEGEND_HEIGHT = 120.dp

/** The most that a panel can fill well. More height only pulls its parts away from each other. */
internal fun PanelContent.usefulHeight(data: PanelData): Dp {
    val values = data.frames.sumOf { frame -> frame.fields.count { it.column !is Column.Times } }.coerceAtLeast(1)
    return when (this) {
        is PanelContent.Stat -> VALUE_HEIGHT * values
        is PanelContent.Gauge -> GAUGE_HEIGHT * values
        is PanelContent.BarGauge -> if (isStanding) STANDING_BAR_HEIGHT else BAR_HEIGHT * values
        is PanelContent.StateTimeline -> BAR_HEIGHT * values + AXIS_AND_LEGEND_HEIGHT
        is PanelContent.Chart, is PanelContent.Diagram, is PanelContent.Listing -> Dp.Infinity
        is PanelContent.Text, is PanelContent.Unsupported -> Dp.Infinity
    }
}

private val PanelContent.BarGauge.isStanding get() = orientation == PanelContent.Orientation.VERTICAL
