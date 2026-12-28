package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection

/** The state that all screens of one dashboard share. Only the main thread uses it. */
internal class OpenDashboard(
    choices: DashboardChoices,
) {
    private val mutableChoices = MutableStateFlow(choices)
    val choices: StateFlow<DashboardChoices> = mutableChoices.asStateFlow()

    /** The last dashboard that loaded, so a screen that comes back does not start with an empty page. */
    var loaded: LoadedDashboard.Ready? = null
    var panels = PanelResults()

    /** True if the next screen or the next attempt must ask the server for the dashboard itself. */
    var isOutdated = true

    /** Tells two loads of the same dashboard apart. */
    var opening = 0
    private var lastOwner: String? = null
    private var isSignedIn: Boolean? = null

    /** The number of screens of the dashboard itself. A link can lead to a dashboard that is already open. */
    var visits = 0

    fun change(change: (DashboardChoices) -> DashboardChoices) = mutableChoices.update(change)

    /** Takes over what a link says, and keeps the other choices. */
    fun start(start: DashboardStart) {
        change { before ->
            before.copy(
                window = start.window ?: before.window,
                selection = VariableSelection(before.selection.values + start.selection.values),
            )
        }
    }

    /**
     * The answers from before a new login can be refusals, so none of them counts. Another owner gets nothing at all,
     * and no choice, because the values of the variables are data too.
     */
    fun noteOwner(current: String?) {
        val before = lastOwner
        val isSignedInNow = current != null
        if (isSignedIn?.equals(isSignedInNow) == false) isOutdated = true
        isSignedIn = isSignedInNow
        if (current == null) return
        if (before != null && before != current) {
            loaded = null
            panels = PanelResults()
            isOutdated = true
            change { DashboardChoices() }
        }
        lastOwner = current
    }
}
