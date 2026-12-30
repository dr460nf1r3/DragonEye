package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableTraits.Place
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

/** What one row of the sheet changes. A variable with filters has several rows. */
@Immutable
internal sealed interface VariableEntry {
    val variable: ResolvedVariable

    data class Value(
        override val variable: ResolvedVariable,
    ) : VariableEntry

    data class Filter(
        override val variable: ResolvedVariable,
        val filter: LabelFilter,
    ) : VariableEntry

    data class NewFilter(
        override val variable: ResolvedVariable,
    ) : VariableEntry

    data class Groups(
        override val variable: ResolvedVariable,
    ) : VariableEntry
}

/**
 * The variables that the user can see and change. A constant belongs to the author of the dashboard. The ones that
 * Grafana has in a menu are less important, so they come after the others.
 */
public fun List<ResolvedVariable>.forUser(): List<ResolvedVariable> =
    filterNot { it.variable.isHidden || it.variable is Variable.Constant }.sortedBy { it.isInMenu }

internal val ResolvedVariable.isInMenu: Boolean get() = variable.traits.place == Place.MENU

/** What the user filters and groups by. It is empty if a link has another kind of value. */
internal val ResolvedVariable.filtered: VariableValue.Filtered
    get() = value as? VariableValue.Filtered ?: VariableValue.Filtered(emptyList())

/** Filters have one row for each filter, and all other types have one for the value. */
internal fun ResolvedVariable.entries(isReadOnly: Boolean = false): List<VariableEntry> {
    val filters = variable as? Variable.Filters ?: return listOf(VariableEntry.Value(this))
    return filtered.filters.map { VariableEntry.Filter(this, it) } +
        listOfNotNull(
            VariableEntry.NewFilter(this).takeUnless { isReadOnly },
            VariableEntry.Groups(this).takeIf { filters.hasGroups },
        )
}
