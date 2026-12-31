package org.dr460nf1r3.dragoneye.core.dashboard.events

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

/** The panels that have a time axis for the events. */
internal fun EventRequest.charts(): List<Panel> =
    resolved.rows
        .asSequence()
        .flatMap { it.panels }
        .filter { it.hasTimeAxis }
        .filter { panel == null || it.key == panel }
        .toList()

internal val Panel.hasTimeAxis: Boolean
    get() = content is PanelContent.TimeSeries || content is PanelContent.StateTimeline

internal fun EventRequest.view(): DashboardView =
    DashboardView(profile = profile, resolved = resolved, window = window, refresh = refresh, widths = emptyMap())
