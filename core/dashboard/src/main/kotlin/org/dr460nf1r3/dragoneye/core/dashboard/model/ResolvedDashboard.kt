package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/** A dashboard with the options and the value of each variable, and with one copy of a panel or row for each repeat. */
@Serializable
public data class ResolvedDashboard(
    val dashboard: Dashboard,
    val variables: List<ResolvedVariable>,
    val rows: List<Row>,
    val links: List<ResolvedLink> = emptyList(),
    /** The variables of each section that has some, with the ones of the sections around it. */
    val sections: Map<SectionKey, List<ResolvedVariable>> = emptyMap(),
    val account: Account? = null,
    /** True if a repeat has more values than the app shows. */
    val hasTooManyCopies: Boolean = false,
    /** The panels that need a variable which still loads. They run no query until it has its value. */
    @Transient
    val waiting: Set<PanelKey> = emptySet(),
)

/** The variables that belong to the [row] itself, in their order. */
public fun ResolvedDashboard.variablesOf(row: Row): List<ResolvedVariable> {
    val own = row.variables.mapTo(mutableSetOf()) { it.name }
    return sections[row.key].orEmpty().filter { it.variable.name in own }
}

/** The variables that count for the [panel]. The ones of its section come first. */
internal fun ResolvedDashboard.variablesOf(panel: Panel): List<ResolvedVariable> =
    panel.section?.let(sections::get) ?: variables
