package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.model.Account
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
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
    val targets: List<Target>,
    val options: QueryOptions,
    val scope: VariableSelection,
    val variables: List<Pair<Variable, Any>>,
)

internal fun DashboardView.questionOf(panel: Panel): PanelQuestion {
    val all = resolved.variablesOf(panel)
    val used = panel.usedNames(all)
    return PanelQuestion(
        profile = profile,
        dashboard = resolved.dashboard.run { uid to title },
        account = resolved.account,
        window = window,
        targets = panel.sentTargets,
        options = panel.query,
        scope = panel.scope,
        variables = all.filter { it.variable.name in used }.map { it.variable to it.content() },
    )
}

/** Null if the view has no such panel. */
internal fun DashboardView.questionOf(key: PanelKey): PanelQuestion? = resolved.panel(key)?.let(::questionOf)
