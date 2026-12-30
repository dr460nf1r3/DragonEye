package org.dr460nf1r3.dragoneye.core.dashboard.kept

import org.dr460nf1r3.dragoneye.core.dashboard.execution.asksAsIn
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotPanel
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
    view: DashboardView,
    asked: Set<PanelKey>,
    problems: Map<PanelKey, StackError>,
): DashboardSnapshot? {
    val known = earlier?.panelsFor(view).orEmpty()
    val carried = known.filterKeys { it !in omitted && problems[it]?.isEndOfEarlierValue != true }
    val all = carried + panels
    val isEmpty = all.isEmpty() && known.isEmpty() && asked.any { problems[it]?.isLimitOfApp != true }
    val hasLoss =
        earlier?.panels.orEmpty().keys.any { key ->
            key in asked && key !in all && key !in omitted && problems[key]?.isOfOneRequest != true
        }
    return if (isEmpty || hasLoss) null else copy(takenAt = all.newest() ?: takenAt, panels = all)
}

/** The results that also answer what the panels of the [view] ask. */
internal fun DashboardSnapshot.panelsFor(view: DashboardView): Map<PanelKey, SnapshotPanel> {
    val before = view.copy(resolved = resolved, window = window)
    return panels.filterKeys { key -> view.asksAsIn(before, key) }
}

/** The events of the [view]. A variable can be in the query of any annotation, so all values must be the same. */
internal fun DashboardSnapshot.eventsFor(view: DashboardView): DashboardEvents? {
    val isSame =
        window == view.window && resolved.dashboard.uid == view.resolved.dashboard.uid &&
            resolved.values() == view.resolved.values()
    return if (isSame) DashboardEvents(events, eventNotices) else null
}

/** What the phone keeps of an answer. One that [isPart] of the dashboard adds to the events [before] it. */
internal fun DashboardEvents.after(
    before: DashboardEvents?,
    isPart: Boolean,
): DashboardEvents {
    val events = before?.byPanel.orEmpty() + byPanel
    val earlier =
        before
            ?.notices
            .orEmpty()
            .takeIf { isPart }
            .orEmpty()
    return DashboardEvents(
        byPanel = events.filterValues { it.isNotEmpty() },
        notices = (earlier + notices.filterIsInstance<EventNotice.Kept>()).distinct(),
    )
}

/**
 * True if the stack works and the app itself cannot give the panel a result, for example because it cannot write the
 * query. The next attempt has the same error, so nothing is worth a wait.
 */
internal val StackError.isLimitOfApp: Boolean get() = this is StackError.NoResult && this !is StackError.QueryFailed

private fun Map<PanelKey, SnapshotPanel>.newest() = values.maxOfOrNull { it.readAt }

private fun ResolvedDashboard.values() =
    listOf(variables.values()) + sections.map { (section, variables) -> section to variables.values() }

private fun List<ResolvedVariable>.values() = associate { it.variable.name to it.value }
