package org.dr460nf1r3.dragoneye.core.dashboard.kept

import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelRequests
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelResults
import org.dr460nf1r3.dragoneye.core.dashboard.execution.askedPanels
import org.dr460nf1r3.dragoneye.core.dashboard.execution.isKeepable
import org.dr460nf1r3.dragoneye.core.dashboard.execution.toKeep
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot.Omission
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.hasLineVariables
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.kept.KeptEntry
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.Dated
import javax.inject.Inject

/** Keeps the results of a starred dashboard. */
internal class SnapshotWriter
    @Inject
    constructor(
        private val writer: KeptWriter,
        private val results: PanelResults,
        private val periods: DashboardPeriods,
        private val requests: PanelRequests,
    ) {
        /** An author can add a variable with parts of log lines later, so an older entry goes. */
        suspend fun save(view: DashboardView) {
            val dashboard = view.resolved.dashboard
            val period = periods.periodOf(dashboard)
            val range = period.rangeOf(view.window)
            val session = results.session(view)
            if (dashboard.hasLineVariables) writer.delete(view.profile, KEPT_DASHBOARD, dashboard.uid)
            if (!view.isKeepable() || range == null || session == null) return
            val panels = session.results
            val confidential = view.confidentialPanels(panels, period)
            val snapshot =
                DashboardSnapshot(
                    takenAt = period.now,
                    resolved = view.resolved,
                    window = view.window,
                    range = range,
                    panels =
                        (panels - confidential)
                            .filterValues { it.state.data.isKeepable }
                            .mapValues { (_, result) -> result.state.toSnapshot() },
                    omitted = confidential.associateWith { Omission.CONFIDENTIAL },
                )
            val asked = view.askedPanels(period, requests).mapTo(mutableSetOf()) { it.key }
            writer.save(view.profile, KEPT_DASHBOARD, dashboard.uid) { last ->
                val events = results.eventsOf(view) ?: last?.run { value.eventsFor(view) }
                val current =
                    snapshot.copy(
                        events = events?.byPanel.orEmpty(),
                        eventNotices = events?.notices.orEmpty().filterIsInstance<EventNotice.Kept>(),
                    )
                val news =
                    current.over(earlier = last?.value, view = view, asked = asked, problems = session.problems)
                news?.let { merged ->
                    KeptEntry(
                        kind = KEPT_DASHBOARD,
                        id = dashboard.uid,
                        value = Dated(merged, merged.takenAt),
                        title = dashboard.title,
                    )
                }
            }
        }

        // Another version of the app can know more about a query, so a kept result is checked again.
        private fun DashboardView.confidentialPanels(
            results: Map<PanelKey, PanelResults.Result>,
            period: QueryPeriod,
        ): Set<PanelKey> =
            resolved.rows
                .asSequence()
                .flatMap { it.panels }
                .filter { results[it.key]?.isConfidential == true || requests.canBeConfidential(this, it, period) }
                .map { it.key }
                .toSet()
    }

private fun DashboardView.isKeepable(): Boolean =
    resolved.dashboard.isStarred && !resolved.dashboard.hasLineVariables && !resolved.isUnfinished

// While a variable loads, a panel can be missing, and the values are not the ones that the user sees at the end.
private val ResolvedDashboard.isUnfinished: Boolean
    get() = waiting.isNotEmpty() || (sections.values + listOf(variables)).any { own -> own.any { it.isLoading } }

// Each panel has its own range, because an older result can be next to a new one.
private fun PanelState.Ready.toSnapshot() =
    SnapshotPanel(data = data.toKeep(), range = range, readAt = readAt, unfiltered = unfiltered)
