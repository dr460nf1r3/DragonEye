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
    val isReplaced = { (name, section): VariableKey ->
        if (section == null) name in link.values else section in link.sections
    }
    return VariableSelection(
        values = values + link.values,
        sections = kept?.sections.orEmpty() + link.sections,
        kept = kept?.kept.orEmpty().filterNotTo(mutableSetOf(), isReplaced) + link.kept,
        linked = kept?.linked.orEmpty().filterNotTo(mutableSetOf(), isReplaced) + link.linked,
    )
}
