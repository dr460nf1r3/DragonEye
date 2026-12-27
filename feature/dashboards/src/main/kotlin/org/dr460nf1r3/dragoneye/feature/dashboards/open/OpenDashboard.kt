package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection

/** The state that all screens of one dashboard share. Only the main thread uses it. */
internal class OpenDashboard(
    choices: DashboardChoices,
) {
    val choices = MutableStateFlow(choices)

    /** The last dashboard that loaded, so a screen that comes back does not start with an empty page. */
    var loaded: LoadedDashboard.Ready? = null
    var panels = PanelResults()

    /** True if the next screen or the next attempt must ask the server for the dashboard itself. */
    var isOutdated = true

    /** Tells two loads of the same dashboard apart. */
    var opening = 0
    private var session: Session? = null

    /** The number of screens of the dashboard itself. A link can lead to a dashboard that is already open. */
    var visits = 0

    /** Takes over what a link says, and keeps the other choices. */
    fun start(start: DashboardStart) {
        choices.update { before ->
            before.copy(
                window = start.window ?: before.window,
                selection = VariableSelection(before.selection.values + start.selection.values),
            )
        }
    }

    /** The answers from before a new login can be refusals, so none of them counts. */
    fun noteSession(isSignedIn: Boolean) {
        val current = if (isSignedIn) Session.SIGNED_IN else Session.SIGNED_OUT
        val previous = session
        if (previous != null && previous != current) isOutdated = true
        session = current
    }

    private enum class Session { SIGNED_IN, SIGNED_OUT }
}
