package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.startSelection

/** The state that all screens of one dashboard share. Only the main thread uses it. */
internal class OpenDashboard(
    choices: DashboardChoices,
) {
    private val mutableChoices = MutableStateFlow(choices)
    val choices: StateFlow<DashboardChoices> = mutableChoices.asStateFlow()

    /** The last dashboard that loaded, so a screen that comes back does not start with an empty page. */
    var loaded: LoadedDashboard.Ready? = null

    /** What the screen shows. It is newer than [loaded] while some variables still load. */
    var shown: LoadedDashboard.Ready? = null
    var panels = PanelResults()

    /** True if the next screen or the next attempt must ask the server for the dashboard itself. */
    var isOutdated = true

    /** Tells two loads of the same dashboard apart. */
    var opening = 0
    private var lastOwner: ChoiceOwner? = null

    // The link that led to the dashboard, as long as the owner of the choices is not known.
    private var link: DashboardStart? = null

    /** The number of screens of the dashboard itself. A link can lead to a dashboard that is already open. */
    var visits = 0

    fun change(change: (DashboardChoices) -> DashboardChoices) = mutableChoices.update(change)

    /** Takes over what a link says, and keeps the other choices. */
    fun start(start: DashboardStart) {
        link = start
        follow(start)
    }

    private fun follow(link: DashboardStart) =
        change { before ->
            before.copy(
                window = link.window ?: before.window,
                selection = before.selection.joined(link.selection),
            )
        }

    private fun VariableSelection.joined(link: VariableSelection): VariableSelection {
        val dashboard = shown?.run { resolved.dashboard }
        return dashboard?.startSelection(kept = this, link = link)
            ?: VariableSelection(
                values = values + link.values,
                sections = sections + link.sections,
                fromLink = fromLink + link.fromLink,
            )
    }

    /**
     * The answers from before a new login can be refusals, so none of them counts. Another owner gets nothing at all
     * but the values of the link that led to the dashboard.
     */
    fun noteOwner(current: ChoiceOwner) {
        if (lastOwner?.run { user != current.user } == true) isOutdated = true
        lastOwner = current
        val before = choices.value.owner ?: current
        val owner = before.continuedBy(current)
        if (owner == null) forget()
        change { it.copy(owner = owner ?: current) }
        if (current.user != null) link = null
    }

    private fun forget() {
        loaded = null
        shown = null
        panels = PanelResults()
        isOutdated = true
        change { DashboardChoices() }
        link?.let(::follow)
    }
}
