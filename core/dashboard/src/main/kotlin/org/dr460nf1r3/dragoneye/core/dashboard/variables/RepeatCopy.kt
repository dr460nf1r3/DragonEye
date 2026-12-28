package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

// The [size] is the one of a copy with all that is in it, which the budget counts here and nowhere else.
// Grafana also shows a panel one time if its variable does not exist.
internal fun Interpolation.copiesOf(
    repeat: String?,
    parent: RepeatCopy,
    budget: CopyBudget,
    size: Int = 1,
): List<RepeatCopy> {
    val options = choicesOf(repeat, parent)
    return if (repeat == null || options == null) {
        listOf(parent)
    } else {
        budget.take(options, size).map { parent.with(name = repeat, option = it) }
    }
}

private fun Interpolation.choicesOf(
    repeat: String?,
    parent: RepeatCopy,
): List<VariableOption>? = repeat?.let(within(parent.scope).variables::choicesOf)

// A value and the title of a row can contain the text that separates two repeats, and also the code for it.
private val PERCENT_OF_CODE = Regex("%(?=2)")
private val SEPARATOR = Regex("""/(?=[A-Za-z0-9_]+=)""")

/** The values that one copy of a repeated panel or row has. */
internal class RepeatCopy(
    val scope: VariableSelection = VariableSelection(),
    /** Makes the key of a panel unique. It has no number, because the options can change their order. */
    val suffix: String = "",
) {
    fun keyOf(row: Row): SectionKey = SectionKey(row.key.value.withoutRepeats() + suffix)

    fun keyOf(panel: Panel): PanelKey = PanelKey(panel.key.value.withoutRepeats() + suffix)

    fun with(
        name: String,
        option: VariableOption,
    ): RepeatCopy =
        RepeatCopy(
            scope = VariableSelection(scope.values + (name to VariableValue.Chosen(listOf(option)))),
            suffix = "$suffix/$name=${option.value.withoutRepeats()}",
        )
}

// The same text without a part that looks like the key of a repeat. Two texts never become equal.
private fun String.withoutRepeats(): String = replace(PERCENT_OF_CODE, "%25").replace(SEPARATOR, "%2F")
