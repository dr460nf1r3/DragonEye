package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

fun customVariable(
    name: String,
    options: List<String>,
    chosen: List<String> = options.take(1),
    isMulti: Boolean = false,
    label: String? = null,
): ResolvedVariable {
    val variable =
        Variable.Custom(
            name = name,
            label = label,
            isHidden = false,
            saved = null,
            options = options.map(::option),
            choice = Variable.Choice(isMulti = isMulti, hasAll = isMulti, allValue = null),
        )
    return ResolvedVariable(variable, variable.options, VariableValue.Chosen(chosen.map(::option)))
}

/** A query on Prometheus with one value and without a regular expression. */
fun queryVariable(
    name: String,
    query: String,
): Variable.Query =
    Variable.Query(
        name = name,
        label = null,
        isHidden = false,
        saved = null,
        sourceUid = "prometheus",
        query = query,
        regex = null,
        sort = Variable.Sort(Variable.Sort.Order.NONE, isDescending = false),
        hasTimeRefresh = false,
        choice = Variable.Choice(isMulti = false, hasAll = false, allValue = null),
    )

fun filterVariable(
    vararg filters: LabelFilter,
    hasGroups: Boolean = false,
    groups: List<String> = emptyList(),
): ResolvedVariable {
    val variable =
        Variable.Filters(
            name = "filters",
            label = null,
            isHidden = false,
            saved = null,
            sourceUid = "prometheus",
            hasGroups = hasGroups,
        )
    return ResolvedVariable(variable, emptyList(), VariableValue.Filtered(filters.toList(), groups))
}

fun switchVariable(
    name: String,
    isOn: Boolean = false,
): ResolvedVariable {
    val variable =
        Variable.Switch(name = name, label = null, isHidden = false, saved = null, onValue = "1", offValue = "0")
    val options = listOf(option("1"), option("0"))
    return ResolvedVariable(variable, options, VariableValue.Chosen(listOf(options[if (isOn) 0 else 1])))
}

fun option(text: String) = VariableOption(text = text, value = text)
