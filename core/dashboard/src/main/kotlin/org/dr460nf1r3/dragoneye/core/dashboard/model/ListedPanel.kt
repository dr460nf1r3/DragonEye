package org.dr460nf1r3.dragoneye.core.dashboard.model

/** A panel before its first query. A surface gets no values of a panel with a [refusal]. */
public data class ListedPanel(
    val panel: Panel,
    val refusal: Refusal? = null,
    /** The variables that decide what the panel shows and if it is visible, also through another variable. */
    val variables: Set<VariableKey> = emptySet(),
) {
    public enum class Refusal {
        /** Its result can have a part of a log line or a span. */
        CONFIDENTIAL,

        /** The app does not have one of its transformations, so its values would be wrong. */
        TRANSFORMATION,
    }
}

/**
 * What a surface needs of the [selection] to show the panel again. A copy of a repeat keeps its own value, or it would
 * not exist with another selection.
 */
public fun ListedPanel.selectionFrom(selection: VariableSelection): VariableSelection {
    val fixed = panel.scope.values
    val (inSections, inDashboard) = variables.partition { it.section != null }
    return VariableSelection(
        values = inDashboard.valuesOf(fixed, selection.values),
        sections =
            inSections
                .groupBy { checkNotNull(it.section) }
                .mapValues { (section, keys) -> keys.valuesOf(fixed, selection.sections[section].orEmpty()) }
                .filterValues { it.isNotEmpty() },
    )
}

private fun List<VariableKey>.valuesOf(
    fixed: Map<String, VariableValue>,
    chosen: Map<String, VariableValue>,
): Map<String, VariableValue> = mapNotNull { (name) -> (fixed[name] ?: chosen[name])?.let { name to it } }.toMap()
