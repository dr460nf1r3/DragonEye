package org.dr460nf1r3.dragoneye.feature.dashboards.open

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState

/** The results of all panels that were visible, also of the ones that the user scrolled away. */
internal data class PanelResults(
    val subject: Any? = null,
    val shown: Map<PanelKey, PanelResult> = emptyMap(),
    /** The panels on the screen that have a query. */
    val asked: Set<PanelKey> = emptySet(),
    /** The panels that did not answer the refresh of the user yet. */
    val awaited: Set<PanelKey> = emptySet(),
) {
    /** A panel that did not answer for the first time yet does not count. */
    val hasNoNewAnswer: Boolean
        get() {
            val known = asked.mapNotNull(shown::get).filter { it.answer != null || it.error != null }
            return known.isNotEmpty() && known.all { it.error != null }
        }
}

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
    val answered = if (before == null) emptySet() else changed.filterValues { it != PanelState.Loading }.keys
    return copy(shown = shown + results, awaited = awaited - answered)
}

internal fun DashboardSnapshot.toResults(subject: Any): PanelResults =
    PanelResults(
        subject = subject,
        shown = panels.mapValues { (_, panel) -> PanelResult(panel.run { PanelState.Ready(data, range, readAt) }) },
    )
