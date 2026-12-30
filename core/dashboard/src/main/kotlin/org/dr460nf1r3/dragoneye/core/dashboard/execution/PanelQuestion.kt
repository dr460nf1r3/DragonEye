package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.model.Account
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.variablesOf
import org.dr460nf1r3.dragoneye.core.dashboard.variables.content
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Everything that decides which result a panel can show. */
internal data class PanelQuestion(
    val profile: Profile,
    val dashboard: Pair<String, String>,
    val account: Account?,
    val window: TimeWindow,
    /** The panel and the ones whose results it shows. */
    val parts: List<Part>,
) {
    data class Part(
        val targets: List<Target>,
        val options: QueryOptions,
        val transformations: List<Transformation>,
        val listing: PanelContent.Listing?,
        val scope: VariableSelection,
        val variables: List<Pair<Variable, Any>>,
    )
}

internal fun DashboardView.questionOf(panel: Panel): PanelQuestion =
    PanelQuestion(
        profile = profile,
        dashboard = resolved.dashboard.run { uid to title },
        account = resolved.account,
        window = window,
        parts = resolved.sourcesOf(panel).map(::partOf),
    )

private fun DashboardView.partOf(panel: Panel): PanelQuestion.Part {
    val all = resolved.variablesOf(panel)
    val used = panel.usedNames(all)
    return PanelQuestion.Part(
        targets = panel.sentTargets,
        options = panel.query,
        transformations = panel.transformations,
        listing = panel.content as? PanelContent.Listing,
        scope = panel.scope,
        variables = all.filter { it.variable.name in used }.map { it.variable to it.content() },
    )
}

/** Null if the view has no such panel. */
internal fun DashboardView.questionOf(key: PanelKey): PanelQuestion? = resolved.panel(key)?.let(::questionOf)

/** True if an answer for the [panel] of the [earlier] view also is one for this view. */
internal fun DashboardView.asksAsIn(
    earlier: DashboardView?,
    panel: PanelKey,
): Boolean = questionOf(panel)?.let { it == earlier?.questionOf(panel) } == true

internal fun DashboardView.panelsAsIn(earlier: DashboardView): Set<PanelKey> =
    resolved.rows
        .flatMap { it.panels }
        .map { it.key }
        .filterTo(mutableSetOf()) { asksAsIn(earlier, it) }
