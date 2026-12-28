package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** Decides if a row, a tab or a panel is visible. */
@Serializable
public data class Conditions(
    val items: List<Condition>,
    /** True if all [items] must be met, false if one is sufficient. */
    val isEachNeeded: Boolean,
    /** True if the element is visible while the conditions are met, false if it is hidden then. */
    val isShownWhenMet: Boolean,
)

/** True if the element is visible. The [results] are the ones of the conditions that say something. */
internal fun Conditions.isMetWith(results: List<Boolean>): Boolean {
    val isMet = if (isEachNeeded) results.all { it } else results.any { it }
    return results.isEmpty() || isMet == isShownWhenMet
}

/**
 * True if the panel is visible with the [state] of its queries. A panel that depends on its data is visible until the
 * first answer is there, and it must stay in the view when it is not visible, or no query can show it again.
 */
public fun Panel.isVisibleWith(state: PanelState?): Boolean {
    val hasData =
        when (state) {
            is PanelState.Ready -> state.data.frames.any { it.hasRows }
            is PanelState.Failed -> false
            PanelState.Loading, null -> null
        }
    val results = conditions?.items.orEmpty().filterIsInstance<Condition.OnData>()
    return hasData == null || conditions?.isMetWith(results.map { it.isExpected == hasData }) != false
}

private val Frame.hasRows: Boolean
    get() = fields.any { it.column.size > 0 }

/** The variables that decide about the element. */
internal fun Conditions.names(): Set<String> =
    items.filterIsInstance<Condition.OnVariable>().mapTo(mutableSetOf()) { it.name }

private val Column.size: Int
    get() =
        when (this) {
            is Column.Times -> epochMilliseconds.size
            is Column.Numbers -> values.size
            is Column.Texts -> values.size
            is Column.Booleans -> values.size
        }
