package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.offeredChoice
import org.dr460nf1r3.dragoneye.core.dashboard.time.AUTOMATIC_OPTION
import org.dr460nf1r3.dragoneye.core.dashboard.time.automaticIntervalOf

private const val ALL = "All"
private const val NONE = "None"
private const val SEPARATOR = "\u0000"

/**
 * Puts the values of the variables into the texts of a dashboard. A name that is neither a variable nor one of the
 * [globals] stays in the text, because the data source replaces macros such as `$__rate_interval` itself.
 */
internal class Interpolation(
    variables: List<ResolvedVariable>,
    private val globals: Globals,
    private val scope: VariableSelection = VariableSelection(),
) {
    private val variables = variables.associateBy { it.variable.name }

    /** For a PromQL or a LogQL expression. */
    fun expression(
        text: String,
        isLogQl: Boolean = false,
    ): String = replace(text, if (isLogQl) ValueFormat.LOKI else ValueFormat.PROMETHEUS)

    /** For the other texts, which have no default format of the data source. An address has another [format]. */
    fun plain(
        text: String,
        format: ValueFormat = ValueFormat.GLOB,
    ): String = replace(text, format)

    /** For a text that the user reads. */
    fun label(text: String): String = replace(text, ValueFormat.TEXT)

    /** For a regular expression of the dashboard itself. */
    fun regex(text: String): String = replace(text, ValueFormat.REGEX)

    /** For the UID of a data source. A query has one data source, so the first one of a list counts. */
    fun source(text: String): String =
        replaceReferences(text) { reference -> valueOf(reference)?.run { values.firstOrNull() } }

    /**
     * The name of a variable with several values and without a format in the [text]. Only the data source knows how a
     * list looks in its language, for example with quotes and commas.
     */
    fun ambiguousIn(text: String): String? =
        referencesIn(text)
            .filter { it.format == null }
            .firstOrNull { reference -> valueOf(reference)?.run { allText == null && values.size > 1 } == true }
            ?.name

    /** One text for each value, if a variable in the [text] has several of them. */
    fun each(text: String): List<String> =
        replaceReferences(text) { reference ->
            valueOf(reference)?.run { allText ?: values.joinToString(SEPARATOR) }
        }.split(SEPARATOR)

    fun with(
        more: Map<String, String> = emptyMap(),
        scope: VariableSelection = this.scope,
    ): Interpolation = Interpolation(variables.values.toList(), globals.with(more), scope)

    /**
     * The options that the value of [name] stands for, or null if there is no such variable. A variable without a value
     * has one option without a value, so a repeated panel does not disappear.
     */
    fun choicesOf(name: String): List<VariableOption>? =
        variables[name]?.let { variable ->
            variable.optionsOf(scope.valueOf(variable)).ifEmpty {
                val text = if (variable.variable.offeredChoice.hasAll) ALL else NONE
                listOf(VariableOption(text = text, value = ""))
            }
        }

    private fun replace(
        text: String,
        default: ValueFormat,
    ): String =
        replaceReferences(text) { reference ->
            val value = valueOf(reference)
            when {
                value == null -> globals.textOf(reference)
                reference.format == null -> default.format(value)
                else -> ValueFormat.format(name = reference.format, value = value)
            }
        }

    private fun valueOf(reference: Reference): ReferencedValue? =
        variables[reference.name]
            ?.takeIf { reference.path == null }
            ?.let { it.withInterval(it.reference(scope.valueOf(it)), globals) }
}

private fun VariableSelection.valueOf(variable: ResolvedVariable) = values[variable.variable.name] ?: variable.value

private fun ResolvedVariable.withInterval(
    value: ReferencedValue,
    globals: Globals,
): ReferencedValue =
    if (variable is Variable.Interval && value.values == listOf(AUTOMATIC_OPTION.value)) {
        val interval = globals.valueOf(automaticIntervalOf(variable))
        value.copy(options = value.options.map { it.copy(value = interval ?: it.value) })
    } else {
        value
    }
