package org.dr460nf1r3.dragoneye.feature.dashboards.open

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState

/** The results of all panels that were visible, also of the ones that the user scrolled away. */
internal data class PanelResults(
    /** What the results answer. Null as long as there are none. */
    val view: DashboardView? = null,
    val shown: Map<PanelKey, PanelResult> = emptyMap(),
    /** The panels on the screen that have a query. */
    val asked: Set<PanelKey> = emptySet(),
    /** The panels that did not answer the refresh of the user or the new [opening] yet. */
    val awaited: Set<PanelKey> = emptySet(),
    /** The load of the dashboard that the panels were asked for. */
    val opening: Int = 0,
) {
    /** A panel that did not answer for the first time yet does not count. */
    val hasNoNewAnswer: Boolean
        get() {
            val known = asked.mapNotNull(shown::get).filter { it.answer != null || it.error != null }
            return known.isNotEmpty() && known.all { it.error != null }
        }
}

/** True until the first query of the next [opening], if there are answers that it asks for again. */
internal fun PanelResults.isBefore(opening: Int): Boolean =
    this.opening != opening && shown.values.any { it.answer != null }

/** Another [view] only gets the answers of the [same] panels. An error can have another reason there. */
internal fun PanelResults.movedTo(
    view: DashboardView,
    same: Set<PanelKey>,
): PanelResults =
    copy(
        view = view,
        shown =
            shown
                .filter { (key, last) -> key in same && last.answer != null }
                .mapValues { (_, last) -> PanelResult(last.answer) },
        awaited = awaited intersect same,
    )

/**
 * Takes the next [states] of the viewer. The viewer repeats the states that did not change, so an answer is a state
 * that is not the same object as in the states [before].
 */
internal fun PanelResults.after(
    states: Map<PanelKey, PanelState>,
    before: Map<PanelKey, PanelState>?,
): PanelResults {
    val changed = states.filter { (key, state) -> before == null || before[key] !== state }
    val results = changed.mapValues { (key, state) -> (shown[key] ?: PanelResult()).after(state) }
    val answered = changed.filterValues { it.isAnswer }.keys
    return copy(shown = shown + results, awaited = awaited - answered)
}

private val PanelState.isAnswer: Boolean
    get() =
        when (this) {
            PanelState.Loading -> false
            is PanelState.Ready -> !isDue
            is PanelState.Failed -> true
        }

/** Null for a live dashboard. */
internal fun LoadedDashboard.Ready.savedResults(): PanelResults? = snapshot?.toResults(toView(), opening)

internal fun DashboardSnapshot.toResults(
    view: DashboardView,
    opening: Int,
): PanelResults =
    PanelResults(
        view = view,
        shown = panels.mapValues { (_, panel) -> PanelResult(panel.toState()) },
        opening = opening,
    )
