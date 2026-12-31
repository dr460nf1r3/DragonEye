package org.dr460nf1r3.dragoneye.core.assistant

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardViewer
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardViewer

/** Gives the [result] for each query of the console and then ends, as the engine does. */
internal class ConsoleViewer : DashboardViewer by FakeDashboardViewer() {
    var result: PanelState = ready(PanelData(frames = emptyList(), errors = emptyMap()))
    val views = mutableListOf<DashboardView>()

    override fun panels(view: DashboardView): Flow<Map<PanelKey, PanelState>> {
        views += view
        val key = view.widths.keys.single()
        return flowOf(mapOf(key to PanelState.Loading), mapOf(key to result))
    }
}

internal fun ready(data: PanelData) = PanelState.Ready(data, TimeRange(start = NOW - HOUR, end = NOW), readAt = NOW)
