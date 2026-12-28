package org.dr460nf1r3.dragoneye.core.dashboard.kept

import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelResults
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotPanel
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.kept.Dated
import org.dr460nf1r3.dragoneye.core.kept.KeptEntry
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import javax.inject.Inject

/** Keeps the results of a starred dashboard. */
internal class SnapshotWriter
    @Inject
    constructor(
        private val writer: KeptWriter,
        private val results: PanelResults,
        private val periods: DashboardPeriods,
    ) {
        fun save(view: DashboardView) {
            val dashboard = view.resolved.dashboard
            val range = periods.periodOf(dashboard).rangeOf(view.window)
            val panels = results.session(view)?.results
            if (!dashboard.isStarred || range == null || panels == null) return
            val takenAt = panels.values.maxOfOrNull { it.state.readAt } ?: periods.now()
            val snapshot =
                DashboardSnapshot(
                    takenAt = takenAt,
                    resolved = view.resolved,
                    window = view.window,
                    range = range,
                    panels = panels.mapValues { (_, result) -> result.state.toSnapshot() },
                )
            val entry =
                KeptEntry(
                    kind = KEPT_DASHBOARD,
                    id = dashboard.uid,
                    value = Dated(snapshot, takenAt),
                    title = dashboard.title,
                )
            writer.save(view.profile, entry)
        }
    }

// Each panel has its own range, because an older result can be next to a new one.
private fun PanelState.Ready.toSnapshot() = SnapshotPanel(data = data, range = range, readAt = readAt)
