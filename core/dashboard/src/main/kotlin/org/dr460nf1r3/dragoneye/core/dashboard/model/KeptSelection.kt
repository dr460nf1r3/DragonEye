package org.dr460nf1r3.dragoneye.core.dashboard.model

/** The same values as choices from an earlier visit. */
public fun VariableSelection.asKept(): VariableSelection = copy(kept = keys())

/** The same values as ones that the user did not choose. */
public fun VariableSelection.asLinked(): VariableSelection = copy(linked = keys())

private fun VariableSelection.keys(): Set<VariableKey> {
    val inSections = sections.flatMap { (section, values) -> values.keys.map { VariableKey(it, section) } }
    return values.keys.mapTo(mutableSetOf()) { VariableKey(it) } + inSections
}

/**
 * The [selection] without the kept values that this dashboard does not offer any more. The other ones count as new
 * choices, so a surface keeps them when a host is down later.
 */
public fun ResolvedDashboard.checked(selection: VariableSelection): VariableSelection =
    selection.copy(
        values = variables.offered(selection.values, kept = selection.kept.namesIn(section = null)),
        sections =
            selection.sections.mapValues { (section, values) ->
                sections[section].orEmpty().offered(values, kept = selection.kept.namesIn(section))
            },
        kept = emptySet(),
    )

private fun Set<VariableKey>.namesIn(section: SectionKey?): Set<String> =
    filter { it.section == section }.mapTo(mutableSetOf()) { it.name }

private fun List<ResolvedVariable>.offered(
    values: Map<String, VariableValue>,
    kept: Set<String>,
): Map<String, VariableValue> {
    val now = associate { it.variable.name to it.value }
    val gone = kept.filter { name -> now[name]?.hasPartOf(values[name]) != true }.toSet()
    return (values - gone).mapValues { (name, value) -> if (name in kept) now.getValue(name) else value }
}

private fun VariableValue.hasPartOf(earlier: VariableValue?): Boolean =
    this == earlier || texts().any { it in earlier?.texts().orEmpty() }

private fun VariableValue.texts(): List<String> = (this as? VariableValue.Chosen)?.options.orEmpty().map { it.value }
