package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection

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

    /** For a Prometheus expression. */
    fun expression(text: String): String = replace(text, ValueFormat.PROMETHEUS)

    /** For the other texts of a query, which have no default format of the data source. */
    fun plain(text: String): String = replace(text, ValueFormat.GLOB)

    /** For a text that the user reads. */
    fun label(text: String): String = replace(text, ValueFormat.TEXT)

    /** For a regular expression of the dashboard itself. */
    fun regex(text: String): String = replace(text, ValueFormat.REGEX)

    /** For the UID of a data source. A query has one data source, so the first one of a list counts. */
    fun source(text: String): String =
        replaceReferences(text) { reference -> valueOf(reference)?.run { values.firstOrNull() } }

    fun within(scope: VariableSelection): Interpolation = Interpolation(variables.values.toList(), globals, scope)

    /** The options that the value of [name] stands for, or an empty list if there is no such variable. */
    fun optionsOf(name: String): List<VariableOption> =
        variables[name]?.let { it.optionsOf(currentValue(it)) }.orEmpty()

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
            ?.let { it.reference(currentValue(it)) }

    private fun currentValue(variable: ResolvedVariable) = scope.values[variable.variable.name] ?: variable.value
}
