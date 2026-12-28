package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.execution.sourcesOf
import org.dr460nf1r3.dragoneye.core.dashboard.execution.usedNames
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.namesIn
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.names
import org.dr460nf1r3.dragoneye.core.dashboard.model.variablesOf

/** The variables that decide what the [panel] asks, how it is named and if it is visible, also through another one. */
internal fun ResolvedDashboard.variablesBehind(panel: Panel): Set<VariableKey> =
    sourcesOf(panel).flatMapTo(mutableSetOf(), ::ownVariablesOf)

private fun ResolvedDashboard.ownVariablesOf(panel: Panel): Set<VariableKey> {
    val byKey = rows.associateBy { it.key }
    val around = generateSequence(rows.find { panel in it.panels }) { row -> row.parent?.let(byKey::get) }.toList()
    val nearestFirst = (around.flatMap { it.variables } + dashboard.variables).distinctBy { it.name }
    val source = dashboard.sourceOf(panel)
    val conditions = around.map { it.conditions } + source?.conditions
    val conditional = conditions.filterNotNull().flatMap { it.names() }
    val labels = source?.run { listOfNotNull(title, fields.defaults.displayName) }.orEmpty().flatMap(::namesIn)
    val names = panel.usedNames(variablesOf(panel)) + panel.scope.values.keys + conditional + labels
    return nearestFirst.withSourceNames(names).mapTo(mutableSetOf()) { name ->
        VariableKey(name, around.find { row -> row.variables.any { it.name == name } }?.key)
    }
}

// The panel of the author. A shown one has values in its texts and no condition that is met. A copy has a longer key.
internal fun Dashboard.sourceOf(panel: Panel): Panel? =
    rows
        .flatMap { it.panels }
        .filter { "${panel.key.value}/".startsWith("${it.key.value}/") }
        .maxByOrNull { it.key.value.length }
