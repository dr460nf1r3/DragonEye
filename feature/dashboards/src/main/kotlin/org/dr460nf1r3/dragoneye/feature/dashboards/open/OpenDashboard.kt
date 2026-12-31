package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.auth.owner.ScreenOwner
import org.dr460nf1r3.dragoneye.core.auth.owner.followedBy
import org.dr460nf1r3.dragoneye.core.auth.owner.isReplacedBy
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.startSelection
import org.dr460nf1r3.dragoneye.feature.dashboards.event.AnnotationNotice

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
    var events = KeptEvents()

    private val mutableAnnotationChanges = MutableStateFlow(0)

    /** Counts how many times the app changed an annotation, so each screen of the dashboard reads them again. */
    val annotationChanges: StateFlow<Int> = mutableAnnotationChanges.asStateFlow()

    private val mutableAnnotationNotice = MutableStateFlow<AnnotationNotice?>(null)

    /** The result of a change whose chart is closed, until the user reads it. */
    val annotationNotice: StateFlow<AnnotationNotice?> = mutableAnnotationNotice.asStateFlow()

    /** True if the next screen or the next attempt must ask the server for the dashboard itself. */
    var isOutdated = true

    /** Tells two loads of the same dashboard apart. */
    var opening = 0
    private var lastOwner: ScreenOwner? = null

    // The link that led to the dashboard, as long as the owner of the choices is not known.
    private var link: DashboardStart? = null

    /** The number of screens of the dashboard and its panels. A link can lead to a dashboard that is already open. */
    var visits = 0

    fun show(notice: AnnotationNotice?) {
        mutableAnnotationNotice.value = notice
    }

    fun noteAnnotationChange() = mutableAnnotationChanges.update { it + 1 }

    fun change(change: (DashboardChoices) -> DashboardChoices) = mutableChoices.update(change)

    /** Another owner must not get the results of the last one, or the values of the variables, which are data too. */
    fun forget() {
        loaded = null
        shown = null
        panels = PanelResults()
        events = KeptEvents()
        show(notice = null)
        isOutdated = true
        change { DashboardChoices() }
        link?.let(::follow)
    }

    /** Takes over what a link says, and keeps the other choices. */
    fun start(start: DashboardStart) {
        link = start
        follow(start)
    }

    private fun follow(link: DashboardStart) =
        change { before ->
            before.copy(
                window = link.window ?: before.window,
                timeZone = link.timeZone ?: before.timeZone,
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
    fun noteOwner(current: ScreenOwner) {
        if (lastOwner?.run { user != current.user } == true) isOutdated = true
        lastOwner = current
        val before = choices.value.owner ?: current
        val isReplaced = before.isReplacedBy(current)
        if (isReplaced) forget()
        change { it.copy(owner = if (isReplaced) current else before.followedBy(current)) }
        if (current.user != null) link = null
    }
}
