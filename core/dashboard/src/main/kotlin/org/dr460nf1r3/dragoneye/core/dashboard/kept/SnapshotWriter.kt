package org.dr460nf1r3.dragoneye.core.dashboard.kept

import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelResults
import org.dr460nf1r3.dragoneye.core.dashboard.execution.askedPanels
import org.dr460nf1r3.dragoneye.core.dashboard.execution.canBeConfidential
import org.dr460nf1r3.dragoneye.core.dashboard.execution.isConfidential
import org.dr460nf1r3.dragoneye.core.dashboard.execution.targetsOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot.Omission
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotPanel
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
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
        suspend fun save(view: DashboardView) {
            val dashboard = view.resolved.dashboard
            val period = periods.periodOf(dashboard)
            val range = period.rangeOf(view.window)
            val session = results.session(view)
            if (!dashboard.isStarred || range == null || session == null) return
            val panels = session.results
            val confidential = view.confidentialPanels(panels, period)
            val snapshot =
                DashboardSnapshot(
                    takenAt = period.now,
                    resolved = view.resolved,
                    window = view.window,
                    range = range,
                    panels = (panels - confidential).mapValues { (_, result) -> result.state.toSnapshot() },
                    omitted = confidential.associateWith { Omission.CONFIDENTIAL },
                )
            val asked = view.askedPanels(period).mapTo(mutableSetOf()) { it.key }
            writer.save(view.profile, KEPT_DASHBOARD, dashboard.uid) { last ->
                snapshot.over(last?.value, asked, session.problems)?.let { merged ->
                    KeptEntry(
                        kind = KEPT_DASHBOARD,
                        id = dashboard.uid,
                        value = Dated(merged, merged.takenAt),
                        title = dashboard.title,
                    )
                }
            }
        }

        private fun DashboardView.confidentialPanels(
            results: Map<PanelKey, PanelResults.Result>,
            period: QueryPeriod,
        ): Set<PanelKey> =
            resolved.rows
                .asSequence()
                .flatMap { it.panels }
                .filter { isConfidential(it, results, period) }
                .map { it.key }
                .toSet()

        private fun DashboardView.isConfidential(
            panel: Panel,
            results: Map<PanelKey, PanelResults.Result>,
            period: QueryPeriod,
        ): Boolean {
            val targets = targetsOf(panel, period)
            val data = results[panel.key]?.run { state.data }
            return if (data == null) panel.canBeConfidential(targets) else panel.isConfidential(targets, data)
        }
    }

// Each panel has its own range, because an older result can be next to a new one.
private fun PanelState.Ready.toSnapshot() = SnapshotPanel(data = data, range = range, readAt = readAt)
