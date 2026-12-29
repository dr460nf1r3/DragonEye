package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.PointNames
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.time.ZoneId

/**
 * Puts the values of the variables into the texts of a dashboard. A name that is neither a variable nor one of the
 * [globals] stays in the text, because the data source replaces macros such as `$__rate_interval` itself.
 */
internal class Interpolation(
    val variables: CurrentValues,
    private val globals: Globals,
    private val point: PointNames? = null,
    /** What the values can add to all texts of this object and of the ones that it makes. */
    val budget: TextBudget = TextBudget(),
) {
    val zone: ZoneId get() = globals.zone

    constructor(
        variables: List<ResolvedVariable>,
        globals: Globals,
        scope: VariableSelection = VariableSelection(),
        budget: TextBudget = TextBudget(),
    ) : this(CurrentValues(variables, scope), globals, budget = budget)

    /** For the text that the variable [name] has for "All", which must not use the variable again. */
    fun without(name: String): Interpolation = copied(variables = variables.without(name))

    fun within(scope: VariableSelection): Interpolation = copied(variables = variables.within(scope))

    fun within(budget: TextBudget): Interpolation = copied(budget = budget)

    /** Also with the names that only a [point] of a panel has. */
    fun withPoint(point: PointNames): Interpolation = copied(point = point)

    fun with(more: Map<String, String>): Interpolation = copied(globals = globals.with(more))

    /** The [text] as a query in the [language]. No free value changes its structure. */
    fun query(
        text: String,
        language: QueryLanguage,
    ): Outcome<String> {
        val writer = QueryWriter(language, zone)
        return when {
            !write(text, writer) -> Outcome.Failure(StackError.TextTooLong)
            writer.refused.isNotEmpty() -> Outcome.Failure(StackError.ValueRefused(writer.refused))
            else -> Outcome.Success(writer.toString())
        }
    }

    /** What the variable of the [reference] has now. Null if there is no such variable. */
    fun valueOf(reference: Reference): ReferencedValue? = variables.valueOf(reference, globals)

    /** False if the values make the text too long. */
    fun write(
        text: String,
        writer: TextWriter,
    ): Boolean {
        readParts(text) { part, reference ->
            if (reference == null) {
                writer.write(part)
            } else if (!write(part, reference, writer)) {
                return false
            }
        }
        return true
    }

    // Only the author of the dashboard writes the text for "All", so it can have references to other variables.
    private fun write(
        part: String,
        reference: Reference,
        writer: TextWriter,
    ): Boolean {
        val variable = variables.find(reference.name)
        val room = budget.left
        val value = (valueOf(reference) ?: globalOf(reference))?.copy(room = room)
        val text =
            value?.let { writer.textOf(it, reference) }
                ?: globals.pageText(reference, variables, room)?.let { writer.addressOf(it, reference) }
        return when {
            text == null -> {
                writer.write(part)
                true
            }

            !budget.take(text) -> {
                false
            }

            variable != null && value?.isAll == true && value.fixedText != null -> {
                without(value.name).write(text, writer)
            }

            else -> {
                writer.write(text)
                true
            }
        }
    }

    private fun globalOf(reference: Reference): ReferencedValue? =
        point?.textOf(reference.name, reference.path?.parts.orEmpty())?.let {
            ReferencedValue.single(reference.name, value = it)
        }
            ?: globals.valueOf(reference)

    private fun copied(
        variables: CurrentValues = this.variables,
        globals: Globals = this.globals,
        point: PointNames? = this.point,
        budget: TextBudget = this.budget,
    ) = Interpolation(variables = variables, globals = globals, point = point, budget = budget)
}

/** The [text] with the values, or null if they make it too long. */
internal fun Interpolation.replaceOrNull(
    text: String,
    default: ValueFormat,
): String? {
    val writer = TextWriter(default::format, zone)
    return if (write(text, writer)) writer.toString() else null
}
