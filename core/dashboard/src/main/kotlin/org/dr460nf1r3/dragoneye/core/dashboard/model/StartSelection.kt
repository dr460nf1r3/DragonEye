package org.dr460nf1r3.dragoneye.core.dashboard.model

/**
 * The values with which this dashboard opens. A value of the [link] wins over the [kept] one, and a variable that
 * neither of them has keeps the value of the dashboard. The texts of the link get their meaning here, one time, so the
 * same text stays an option if the user selects it.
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
        values =
            values +
                link.values.mapValues { (name, value) ->
                    if (name in link.fromLink) read(name, value) else value
                },
        sections = kept?.sections.orEmpty() + link.sections,
        kept = kept?.kept.orEmpty().filterNotTo(mutableSetOf(), isReplaced) + link.kept,
    )
}

// An old link can have the groups of a filter under a name of their own.
private fun Dashboard.read(
    name: String,
    value: VariableValue,
): VariableValue {
    val variable =
        variables.find { it.name == name }
            ?: variables.filterIsInstance<Variable.Filters>().find { it.oldGroupName == name }
    return variable?.meaningOf(value) ?: value
}
