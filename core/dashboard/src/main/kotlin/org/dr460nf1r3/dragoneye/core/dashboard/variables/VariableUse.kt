package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.namesIn
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.offeredChoice

/** The names in the texts that decide about the options and the value. */
internal fun Variable.usedNames(): Set<String> {
    val texts =
        when (this) {
            is Variable.Query -> queryFields.values + listOf(query, sourceUid, regex)

            is Variable.DataSource -> listOf(regex)

            is Variable.Custom -> options.flatMap(VariableOption::texts)

            is Variable.Constant -> (saved as? VariableValue.Chosen)?.options.orEmpty().map { it.value }

            is Variable.Filters -> listOf(sourceUid)

            is Variable.Interval,
            is Variable.Textbox,
            is Variable.Switch,
            is Variable.Unsupported,
            -> emptyList()
        }
    return texts.filterNotNull().flatMapTo(mutableSetOf(), ::namesIn) - name
}

internal fun VariableOption.texts(): List<String> = fields.values + listOf(text, value)

/** Adds the variables that the text for "All" of another one uses. */
internal fun Collection<Variable>.withInnerNames(names: Set<String>): Set<String> = withNames(names) { it.innerNames() }

/** Adds the variables that decide about the options and the value of another one. */
internal fun Collection<Variable>.withSourceNames(names: Set<String>): Set<String> =
    withNames(names) { variable ->
        variable.innerNames() + variable.usedNames() + listOfNotNull((variable as? Variable.Filters)?.oldGroupName)
    }

private fun Variable.innerNames(): Set<String> = namesIn(offeredChoice.allValue.orEmpty())

private fun Collection<Variable>.withNames(
    names: Set<String>,
    next: (Variable) -> Set<String>,
): Set<String> {
    val byName = associateBy { it.name }
    val all = names.toMutableSet()
    var added = names
    while (added.isNotEmpty()) {
        added =
            added
                .flatMap { name -> byName[name]?.let(next).orEmpty() }
                .filterTo(mutableSetOf(), all::add)
    }
    return all
}

/** A variable and the names of the ones that must have a value before it. */
internal data class LoadStep(
    val variable: Variable,
    val waitsFor: Set<String>,
    /** The names of the variables that use each other, if this one is the first of them. */
    val cycle: List<String> = emptyList(),
)

/**
 * Each variable after the ones that it uses. Variables can use each other by mistake. The first one of such a cycle
 * then does not wait for the others, and its query has an open reference.
 */
internal fun List<Variable>.loadOrder(): List<LoadStep> {
    val steps = mutableListOf<LoadStep>()
    var open = distinctBy { it.name }.associateWith { withInnerNames(it.usedNames()) - it.name }
    val done = mutableSetOf<String>()
    while (open.isNotEmpty()) {
        val names = open.keys.mapTo(mutableSetOf()) { it.name }
        val ready = open.filterValues { used -> used.none(names::contains) }
        val cycle = if (ready.isEmpty()) open.firstCycle() else emptyList()
        val next = ready.ifEmpty { open.filterKeys { it.name == cycle.first() } }
        next.mapTo(steps) { (variable, used) -> LoadStep(variable, waitsFor = used.intersect(done), cycle = cycle) }
        next.keys.mapTo(done) { it.name }
        open = open - next.keys
    }
    return steps
}

// While no variable is ready, at least one of the open ones reaches itself. The others can only wait for a cycle.
private fun Map<Variable, Set<String>>.firstCycle(): List<String> {
    val reached = entries.associate { (variable, used) -> variable.name to keys.withNames(used, ::getValue) }
    val first = reached.entries.first { (name, names) -> name in names }
    return listOf(first.key) + first.value.filter { it != first.key && first.key in reached[it].orEmpty() }
}
