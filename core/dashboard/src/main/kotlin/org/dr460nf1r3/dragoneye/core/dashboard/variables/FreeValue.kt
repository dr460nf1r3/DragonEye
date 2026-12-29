package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

private val NO_FILTERS = VariableValue.Filtered(emptyList())

/**
 * Finds out if the value is a free one. The options of some variables can contain the value of another one, so they
 * are free with the ones that they [used].
 */
internal fun ResolvedVariable.checkedFor(used: List<ResolvedVariable> = emptyList()): ResolvedVariable {
    val names = variable.usedNames()
    val isBuiltFromOthers = variable is Variable.Custom || variable is Variable.Constant
    val hasFreeOptions = isBuiltFromOthers && used.any { it.isFree && it.variable.name in names }
    return copy(isFree = hasFreeOptions || !isOffered())
}

// The options of an interval have the value of the user, and a variable without its options only has the value. An
// empty value changes no query.
private fun ResolvedVariable.isOffered(): Boolean {
    val options =
        when {
            variable is Variable.Interval -> variable.options
            problem != null || isLoading -> emptyList()
            else -> options
        }
    val known = (options + variable.saved?.chosenOptions().orEmpty()).mapTo(mutableSetOf("")) { it.value }
    return when (value) {
        VariableValue.All -> true
        is VariableValue.Chosen -> value.options.all { it.value in known }
        is VariableValue.Filtered -> value == variable.saved || value == NO_FILTERS
    }
}
