package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The values that the user selected, by the name of the variable. A missing name has the value of the dashboard. */
@Serializable
public data class VariableSelection(
    val values: Map<String, VariableValue> = emptyMap(),
    /** The values of the variables that belong to a section. */
    val sections: Map<SectionKey, Map<String, VariableValue>> = emptyMap(),
    /** The values from an earlier visit. They only count if the variable still offers them. */
    val kept: Set<VariableKey> = emptySet(),
    /** The variables whose value is a text of a link. Only the dashboard tells what it means, see [startSelection]. */
    val fromLink: Set<String> = emptySet(),
)

/**
 * The [selection] after the variable with the [key] gets the [value]. An old link can have the groups of a filter under
 * another name, and the new value replaces them too.
 */
public fun ResolvedDashboard.select(
    selection: VariableSelection,
    key: VariableKey,
    value: VariableValue,
): VariableSelection {
    val variables = if (key.section == null) variables else sections[key.section].orEmpty()
    val filters = variables.find { it.variable.name == key.name }?.variable as? Variable.Filters
    val fromLink = if (key.section == null) selection.fromLink - key.name else selection.fromLink
    val others = selection.copy(kept = selection.kept - key, fromLink = fromLink)
    return if (key.section == null) {
        others.copy(values = selection.values.with(key.name, value, filters?.oldGroupName))
    } else {
        val section = selection.sections[key.section].orEmpty().with(key.name, value, filters?.oldGroupName)
        others.copy(sections = selection.sections + (key.section to section))
    }
}

private fun Map<String, VariableValue>.with(
    name: String,
    value: VariableValue,
    oldName: String?,
): Map<String, VariableValue> = (if (oldName == null) this else this - oldName) + (name to value)
