package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableProblem
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.offeredChoice
import org.dr460nf1r3.dragoneye.core.dashboard.time.withAutomaticInterval

/** What the user can select, and the option that the variable has if nothing is selected. */
internal class Offer(
    val options: List<VariableOption>,
    private val fallback: VariableOption? = options.firstOrNull(),
    /** Another name for the [fallback] in a dashboard or a link. */
    private val fallbackName: String? = null,
    /** Set if the variable has no options because of it. */
    val problem: VariableProblem? = null,
) {
    /** Keeps the options in the [wanted] value. A dashboard can have the text of an option as its value. */
    fun choose(
        variable: Variable,
        wanted: VariableValue?,
    ): VariableValue {
        val choice = variable.offeredChoice
        val meaning = wanted?.let { variable.meaningOf(it, options) }
        val kept = keep(meaning)
        return when {
            meaning == VariableValue.All && choice.hasAll -> VariableValue.All
            kept.isNotEmpty() -> VariableValue.Chosen(if (choice.isMulti) kept else kept.take(1))
            choice.hasAll -> VariableValue.All
            else -> VariableValue.Chosen(listOfNotNull(fallback))
        }
    }

    private fun keep(wanted: VariableValue?): List<VariableOption> =
        if (wanted is VariableValue.Chosen) wanted.options.mapNotNull(::find).distinct() else emptyList()

    /** By the value, and then by the text. */
    fun find(wanted: VariableOption): VariableOption? =
        options.find { it.value == wanted.withAutomaticInterval().value }
            ?: options.find { it.text == wanted.text }
            ?: fallback?.takeIf { wanted.value == fallbackName }
}
