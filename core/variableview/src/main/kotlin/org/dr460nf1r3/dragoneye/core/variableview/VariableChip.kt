package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableTraits.Place
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

private const val MOST_WITHOUT_OVERVIEW = 4

/** One chip in the row of the variables. */
@Immutable
internal sealed interface VariableChip {
    /** Opens the list of all variables. */
    data object Overview : VariableChip

    data class Value(
        val variable: ResolvedVariable,
    ) : VariableChip

    data class Filter(
        val variable: ResolvedVariable,
        val filter: LabelFilter,
    ) : VariableChip

    data class NewFilter(
        val variable: ResolvedVariable,
    ) : VariableChip

    data class Groups(
        val variable: ResolvedVariable,
    ) : VariableChip

    /** Opens the list of the [variables] that Grafana has in a menu. */
    data class More(
        val variables: List<ResolvedVariable>,
    ) : VariableChip

    data object Reset : VariableChip
}

/** The list of all variables has the reset too, so there is a chip for it only in a dashboard without the list. */
internal fun chipsOf(
    variables: List<ResolvedVariable>,
    isResettable: Boolean = false,
): List<VariableChip> {
    val (inMenu, inRow) = variables.partition { it.variable.traits.place == Place.MENU }
    val hasOverview = inRow.size > MOST_WITHOUT_OVERVIEW
    return listOfNotNull(VariableChip.Overview.takeIf { hasOverview }) +
        inRow.flatMap { it.chips() } +
        listOfNotNull(
            VariableChip.More(inMenu).takeIf { inMenu.isNotEmpty() },
            VariableChip.Reset.takeIf { isResettable && !hasOverview },
        )
}

/** The variables that the user can see and change. A constant belongs to the author of the dashboard. */
public fun List<ResolvedVariable>.forUser(): List<ResolvedVariable> =
    filterNot { it.variable.isHidden || it.variable is Variable.Constant }

/** What the user filters and groups by. It is empty if a link has another kind of value. */
internal val ResolvedVariable.filtered: VariableValue.Filtered
    get() = value as? VariableValue.Filtered ?: VariableValue.Filtered(emptyList())

/** Filters have one chip for each filter, and all other types have one for the value. */
internal fun ResolvedVariable.chips(): List<VariableChip> {
    val filters = variable as? Variable.Filters
    return if (filters != null) {
        filtered.filters.map { VariableChip.Filter(this, it) } +
            VariableChip.NewFilter(this) +
            listOfNotNull(VariableChip.Groups(this).takeIf { filters.hasGroups })
    } else {
        listOf(VariableChip.Value(this))
    }
}
