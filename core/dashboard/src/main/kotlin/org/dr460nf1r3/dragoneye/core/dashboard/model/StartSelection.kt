package org.dr460nf1r3.dragoneye.core.dashboard.model

/**
 * The values with which this dashboard opens. A value of the [link] wins over the [kept] one, and a variable that
 * neither of them has keeps the value of the dashboard.
 */
public fun Dashboard.startSelection(
    kept: VariableSelection?,
    link: VariableSelection,
): VariableSelection {
    val replaced = variables.filterIsInstance<Variable.Filters>().filter { it.oldGroupName in link.values }
    val values = kept?.values.orEmpty() - replaced.mapTo(mutableSetOf()) { it.name }
    return VariableSelection(values + link.values, kept?.sections.orEmpty() + link.sections)
}
