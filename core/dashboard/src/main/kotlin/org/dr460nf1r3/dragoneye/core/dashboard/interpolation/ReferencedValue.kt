package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.offeredChoice
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionOf

private const val OPERATOR = "operator"

/** The value of a variable in the form that the formats need. */
internal data class ReferencedValue(
    val name: String,
    val options: List<VariableOption>,
    val isAll: Boolean = false,
    /** Grafana formats a list with one value differently from a single value. */
    val isList: Boolean = false,
    /** Grafana expects a variable with many choices in a regular expression. */
    val isPattern: Boolean = false,
    /** The text that the dashboard has for "All". It is already a part of a query, so no format escapes it. */
    val fixedText: String? = null,
    /**
     * True if the value is the filters as the data source writes them. The user or a link gives their values, so only a
     * query has the text without a format.
     */
    val isExpression: Boolean = false,
    /** True if the dashboard does not offer the value. See [ResolvedVariable.isFree]. */
    val isFree: Boolean = false,
    /** The values in an address, if they differ from the ones in a text. */
    val inAddress: List<String>? = null,
    /** The most signs that the text can have. A longer one is not complete, and [TextBudget] refuses it. */
    val room: Int = MOST_SIGNS,
) {
    val values: List<String> = options.map { it.value }

    companion object {
        fun single(
            name: String,
            value: String,
            text: String = value,
        ): ReferencedValue = ReferencedValue(name, listOf(VariableOption(text = text, value = value)))
    }
}

/** The options that a value stands for. */
internal fun ResolvedVariable.optionsOf(value: VariableValue): List<VariableOption> =
    when (value) {
        VariableValue.All -> options
        is VariableValue.Chosen -> value.options
        is VariableValue.Filtered -> emptyList()
    }

internal fun ResolvedVariable.reference(value: VariableValue): ReferencedValue {
    val choice = variable.offeredChoice
    val isAll = value == VariableValue.All
    val filters = (value as? VariableValue.Filtered)?.run { addressForm() }
    return ReferencedValue(
        name = variable.name,
        options = filters?.run { listOf(optionOf(expression)) } ?: optionsOf(value),
        isAll = isAll,
        isList = isAll || choice.isMulti,
        isPattern = choice.isMulti || choice.hasAll,
        fixedText = choice.allValue?.takeIf { isAll && it.isNotEmpty() },
        isExpression = filters != null,
        isFree = isFree && !(isAll && !choice.allValue.isNullOrEmpty()),
        inAddress = filters,
    )
}

/**
 * The part of the [value] that the [path] names. The text for "All" has no parts.
 *
 * Ported from `packages/scenes/src/variables/variants/MultiValueVariable.ts` of Grafana Scenes 9.3.0 (Apache-2.0).
 */
internal fun ResolvedVariable.reference(
    value: VariableValue,
    path: FieldPath,
): ReferencedValue {
    val whole = reference(value)
    val index = path.parts.firstOrNull()?.toIntOrNull()
    return when {
        value is VariableValue.Filtered -> {
            if (path.hasBracket) value.reference(whole, path) else whole
        }

        whole.fixedText != null -> {
            whole
        }

        whole.isList && index in whole.options.indices -> {
            whole
                .copy(options = whole.options.slice(listOfNotNull(index)), isList = false)
        }

        else -> {
            whole.copy(options = whole.options.map { fieldOf(it, path) })
        }
    }
}

// A label without a filter gives an empty text. A filter that limits nothing only counts if the label has no other one.
private fun VariableValue.Filtered.reference(
    whole: ReferencedValue,
    path: FieldPath,
): ReferencedValue {
    val found = filters.filter { it.label == path.parts.firstOrNull() }
    val limiting = found.filterNot(LabelFilter::isMatchAll)
    val filter = (limiting + found).firstOrNull()
    val accessor = path.parts.getOrNull(1)
    return when {
        accessor == OPERATOR -> {
            whole.withFilterValues(listOf(filter?.run { operator.sign }.orEmpty()), isList = false).copy(isFree = false)
        }

        accessor != null || filter == null -> {
            whole.withFilterValues(listOf(""), isList = false)
        }

        limiting.isEmpty() -> {
            ReferencedValue(
                name = whole.name,
                options = emptyList(),
                isAll = true,
                fixedText = "",
                inAddress = emptyList(),
            )
        }

        else -> {
            limiting.flatMap(LabelFilter::usedValues).let { whole.withFilterValues(it, isList = it.size != 1) }
        }
    }
}

private fun LabelFilter.usedValues(): List<String> =
    if (operator.hasManyValues) values else listOf(values.firstOrNull().orEmpty())

private fun ReferencedValue.withFilterValues(
    values: List<String>,
    isList: Boolean,
) = ReferencedValue(
    name = name,
    options = values.map { VariableOption(text = it, value = it) },
    isList = isList,
    isPattern = isList,
    isFree = isFree,
)

// A value that is not an option has no fields, and Grafana then gives the value itself.
private fun ResolvedVariable.fieldOf(
    chosen: VariableOption,
    path: FieldPath,
): VariableOption =
    options.find { it.value == chosen.value }?.let { option ->
        val field = option.fields[path.text].orEmpty()
        VariableOption(text = field, value = field)
    } ?: chosen

// One text for each filter and each group. An empty text tells Grafana to drop the filters of the dashboard.
private fun VariableValue.Filtered.addressForm(): List<String> =
    (filters.filter(LabelFilter::isComplete).map(::filterAddress) + groups.map(::groupAddress)).ifEmpty { listOf("") }
