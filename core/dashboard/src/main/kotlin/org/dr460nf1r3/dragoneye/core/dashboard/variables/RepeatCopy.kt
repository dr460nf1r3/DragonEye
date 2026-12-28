package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

// Grafana also shows a panel one time if its variable does not exist.
internal fun Interpolation.copiesOf(
    repeat: String?,
    parent: RepeatCopy,
): List<RepeatCopy> =
    repeat
        ?.let { name -> within(parent.scope).variables.choicesOf(name)?.map { parent.with(name, it) } }
        ?: listOf(parent)

// A value can contain the text that separates two repeats, and also the code for it.
private val PERCENT_OF_CODE = Regex("%(?=2)")
private val SEPARATOR = Regex("""/(?=\w+=)""")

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
            suffix = "$suffix/$name=${option.value.escaped()}",
        )
}

private fun String.escaped() = replace(PERCENT_OF_CODE, "%25").replace(SEPARATOR, "%2F")
