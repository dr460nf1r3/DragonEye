package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

/**
 * Marks a value that nobody but a link knows. The options of some variables can contain the value of another one, so
 * they have the mark of the ones that they [used].
 */
internal fun ResolvedVariable.markedWith(
    kept: KeptVariables,
    used: List<ResolvedVariable> = emptyList(),
): ResolvedVariable {
    val names = variable.usedNames()
    val hasLinkedOptions =
        (variable is Variable.Custom || variable is Variable.Constant) &&
            used.any { it.isFromLink && it.variable.name in names }
    val isOnlyInLink = kept.isLinked(variable.name) && !isOffered()
    return copy(isFromLink = hasLinkedOptions || isOnlyInLink)
}

private fun ResolvedVariable.isOffered(): Boolean {
    val known = knownOptions().mapTo(mutableSetOf()) { it.value }
    return when (value) {
        VariableValue.All -> true
        is VariableValue.Chosen -> value.options.all { it.value in known }
        is VariableValue.Filtered -> value.filters.isEmpty() && value.groups.isEmpty()
    }
}

// The options of an interval have the value of the user, and a variable without its options only has the value.
private fun ResolvedVariable.knownOptions(): List<VariableOption> =
    when {
        variable is Variable.Interval -> variable.options + variable.saved?.chosenOptions().orEmpty()
        problem != null || isLoading -> emptyList()
        else -> options
    }
