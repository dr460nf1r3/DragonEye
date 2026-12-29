package org.dr460nf1r3.dragoneye.core.variableview

import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.chosen

internal val ResolvedVariable.isOn: Boolean
    get() = variable is Variable.Switch && chosen.any { it.value == (variable as Variable.Switch).onValue }

/** The other value of a switch. */
internal fun ResolvedVariable.switched(): VariableValue {
    val switch = variable as? Variable.Switch ?: return value
    val next = if (isOn) switch.offValue else switch.onValue
    return VariableValue.Chosen(listOf(VariableOption(text = next, value = next)))
}

internal fun VariableValue.Filtered.without(filter: LabelFilter): VariableValue.Filtered =
    copy(filters = filters - filter)

/** Puts the [filter] at the place [index], or at the end without one. Null removes the filter there. */
internal fun VariableValue.Filtered.with(
    index: Int?,
    filter: LabelFilter?,
): VariableValue.Filtered {
    val before = filters.take(index ?: filters.size)
    val after = filters.drop((index ?: filters.size) + 1)
    return copy(filters = before + listOfNotNull(filter) + after)
}
