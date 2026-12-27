package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

/** The values that one copy of a repeated panel or row has. */
internal class RepeatCopy(
    val scope: VariableSelection = VariableSelection(),
    /** Makes the key of a panel unique. It has no number, because the options can change their order. */
    val suffix: String = "",
) {
    fun with(
        name: String,
        option: VariableOption,
    ): RepeatCopy =
        RepeatCopy(
            scope = VariableSelection(scope.values + (name to VariableValue.Chosen(listOf(option)))),
            suffix = "$suffix/$name=${option.value}",
        )
}
