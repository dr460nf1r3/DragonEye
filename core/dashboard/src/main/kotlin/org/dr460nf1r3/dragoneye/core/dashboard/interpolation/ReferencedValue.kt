package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.offeredChoice

private const val AUTOMATIC_INTERVAL = "\$__auto"
private const val INTERVAL_MACRO = "\$__interval"

/** The value of a variable in the form that the formats need. */
internal data class ReferencedValue(
    val name: String,
    val options: List<VariableOption>,
    val isAll: Boolean,
    /** Grafana formats a list with one value differently from a single value. */
    val isList: Boolean,
    /** Grafana expects a variable with many choices in a regular expression. */
    val isPattern: Boolean,
    /** The text that the dashboard has for "All". Its author wrote it for the query, so no format escapes it. */
    val allText: String?,
) {
    val values: List<String> = options.map { it.value }
}

/** The options that a value stands for. */
internal fun ResolvedVariable.optionsOf(value: VariableValue): List<VariableOption> =
    when (value) {
        VariableValue.All -> options
        is VariableValue.Chosen -> value.options
    }

internal fun ResolvedVariable.reference(value: VariableValue): ReferencedValue {
    val choice = variable.offeredChoice
    val isAll = value == VariableValue.All
    return ReferencedValue(
        name = variable.name,
        options = optionsOf(value).map { if (variable is Variable.Interval) it.withoutAutomaticInterval() else it },
        isAll = isAll,
        isList = isAll || choice.isMulti,
        isPattern = choice.isMulti || choice.hasAll,
        allText = choice.allValue?.takeIf { isAll && it.isNotEmpty() },
    )
}

// The data source replaces the macro with an interval that fits the period, which is what "auto" means.
private fun VariableOption.withoutAutomaticInterval() =
    if (value.startsWith(AUTOMATIC_INTERVAL)) copy(value = INTERVAL_MACRO) else this
