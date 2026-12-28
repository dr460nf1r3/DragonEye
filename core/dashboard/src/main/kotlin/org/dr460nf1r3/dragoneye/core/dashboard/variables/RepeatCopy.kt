package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

/** The most copies of one row or panel, with the copies of the rows around it. Android needs memory for each one. */
internal const val MOST_COPIES = 1_000

// Grafana also shows a panel one time if its variable does not exist.
internal fun Interpolation.copiesOf(
    repeat: String?,
    parent: RepeatCopy,
): List<RepeatCopy> {
    val options = choicesOf(repeat, parent)?.take(parent.room)
    return if (repeat == null || options == null) {
        listOf(parent)
    } else {
        val room = parent.room / options.size.coerceAtLeast(1)
        options.map { parent.with(name = repeat, option = it, room = room) }
    }
}

/** True if [copiesOf] leaves out a value of the variable. */
internal fun Interpolation.hasTooManyCopies(
    repeat: String?,
    parent: RepeatCopy,
): Boolean = choicesOf(repeat, parent).orEmpty().size > parent.room

private fun Interpolation.choicesOf(
    repeat: String?,
    parent: RepeatCopy,
): List<VariableOption>? = repeat?.let(within(parent.scope).variables::choicesOf)

// A value can contain the text that separates two repeats, and also the code for it.
private val PERCENT_OF_CODE = Regex("%(?=2)")
private val SEPARATOR = Regex("""/(?=[A-Za-z0-9_]+=)""")

/** The values that one copy of a repeated panel or row has. */
internal class RepeatCopy(
    val scope: VariableSelection = VariableSelection(),
    /** Makes the key of a panel unique. It has no number, because the options can change their order. */
    val suffix: String = "",
    /** How many copies an inner repeat can have. It is one or more. */
    val room: Int = MOST_COPIES,
) {
    fun with(
        name: String,
        option: VariableOption,
        room: Int,
    ): RepeatCopy =
        RepeatCopy(
            scope = VariableSelection(scope.values + (name to VariableValue.Chosen(listOf(option)))),
            suffix = "$suffix/$name=${option.value.escaped()}",
            room = room,
        )
}

private fun String.escaped() = replace(PERCENT_OF_CODE, "%25").replace(SEPARATOR, "%2F")
