package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection

/**
 * Puts the values of the variables into the texts of a dashboard. A name that is neither a variable nor one of the
 * [globals] stays in the text, because the data source replaces macros such as `$__rate_interval` itself.
 */
internal class Interpolation(
    val variables: CurrentValues,
    private val globals: Globals,
    private val point: PointNames? = null,
) {
    constructor(
        variables: List<ResolvedVariable>,
        globals: Globals,
        scope: VariableSelection = VariableSelection(),
    ) : this(CurrentValues(variables, scope), globals)

    fun within(scope: VariableSelection): Interpolation = Interpolation(variables.within(scope), globals, point)

    /** Also with the names that only a [point] of a panel has. */
    fun withPoint(point: PointNames): Interpolation = Interpolation(variables, globals, point)

    fun with(more: Map<String, String>): Interpolation = Interpolation(variables, globals.with(more), point)

    fun replace(
        text: String,
        default: DefaultFormat,
    ): String =
        replaceReferences(text) { reference ->
            val value = valueOf(reference)
            if (value == null) globalText(reference, default) else variableText(value, reference, default)
        }

    /** The values that the variable of the [reference] has now. Null if there is no such variable. */
    fun valuesOf(reference: Reference): List<String>? = valueOf(reference)?.values

    fun valueOf(reference: Reference): ReferencedValue? = variables.valueOf(reference, globals)

    fun without(variable: ResolvedVariable): Interpolation = Interpolation(variables.without(variable), globals, point)

    private fun globalText(
        reference: Reference,
        default: DefaultFormat,
    ): String? =
        if (reference.name in PageAddress.NAMES) {
            globals.address?.textOf(reference, variables.addressQuery())
        } else {
            val point = point?.textOf(reference)?.let { ReferencedValue.single(reference.name, value = it) }
            (point ?: globals.valueOf(reference))?.let { formatted(it, reference, default) }
        }

    // Only the author of the dashboard writes the text for "All", so it can have references to other variables.
    private fun variableText(
        value: ReferencedValue,
        reference: Reference,
        default: DefaultFormat,
    ): String {
        val text = formatted(value, reference, default)
        val variable = variables.find(reference.name)
        return if (variable != null && value.isAll && value.fixedText != null) {
            without(variable).replace(text, default)
        } else {
            text
        }
    }

    private fun formatted(
        value: ReferencedValue,
        reference: Reference,
        default: DefaultFormat,
    ): String = reference.format?.let { formatted(value, it, globals.zone) } ?: default.format(value)
}
