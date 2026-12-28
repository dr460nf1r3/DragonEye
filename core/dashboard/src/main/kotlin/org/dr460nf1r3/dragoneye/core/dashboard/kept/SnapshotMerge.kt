package org.dr460nf1r3.dragoneye.core.dashboard.kept

import org.dr460nf1r3.dragoneye.core.dashboard.execution.sourcesOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isEndOfEarlierValue
import org.dr460nf1r3.dragoneye.core.model.isOfOneRequest

/**
 * The one rule for a part of a dashboard that has no new answer: it keeps its earlier content with its earlier age.
 * Null if [earlier] has to stay as it is, because this one has nothing or would lose a part of it to a failure.
 *
 * [asked] are the panels that the app asks for, also the ones that had no turn yet. [problems] are the last errors of
 * them.
 */
internal fun DashboardSnapshot.over(
    earlier: DashboardSnapshot?,
    asked: Set<PanelKey>,
    problems: Map<PanelKey, StackError>,
): DashboardSnapshot? {
    val known = earlier?.panelsFor(resolved, window).orEmpty()
    val carried = known.filterKeys { it !in omitted && problems[it]?.isEndOfEarlierValue != true }
    val all = carried + panels
    val isEmpty = all.isEmpty() && known.isEmpty() && asked.isNotEmpty()
    val hasLoss =
        earlier?.panels.orEmpty().keys.any { key ->
            key in asked && key !in all && key !in omitted && problems[key]?.isOfOneRequest != true
        }
    return if (isEmpty || hasLoss) null else copy(takenAt = all.newest() ?: takenAt, panels = all)
}

/** The results that also answer the queries of [other] in the [window]. */
internal fun DashboardSnapshot.panelsFor(
    other: ResolvedDashboard,
    window: TimeWindow,
): Map<PanelKey, SnapshotPanel> {
    val before = resolved.panels()
    val after = if (isFor(other, window)) other.panels() else emptyMap()
    return panels.filterKeys { key -> key in after && after[key] == before[key] }
}

/** The events of [other] in the [window]. */
internal fun DashboardSnapshot.eventsFor(
    other: ResolvedDashboard,
    window: TimeWindow,
): Map<PanelKey, List<ChartEvent>> = if (isFor(other, window)) events else emptyMap()

private fun DashboardSnapshot.isFor(
    other: ResolvedDashboard,
    window: TimeWindow,
) = this.window == window && resolved.dashboard.uid == other.dashboard.uid && resolved.values() == other.values()

private fun Map<PanelKey, SnapshotPanel>.newest() = values.maxOfOrNull { it.readAt }

private fun ResolvedDashboard.values() = variables.associate { it.variable.name to it.value }

// A panel can show the result of other panels, so a change of one of them also counts.
private fun ResolvedDashboard.panels(): Map<PanelKey, List<Panel>> =
    rows.flatMap { it.panels }.associate { it.key to sourcesOf(it) }
