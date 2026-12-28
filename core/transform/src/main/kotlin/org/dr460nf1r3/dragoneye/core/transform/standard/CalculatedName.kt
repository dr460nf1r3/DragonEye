package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.fields.calculationOf
import org.dr460nf1r3.dragoneye.core.transform.naming

/**
 * The name of the new field if the user gives none.
 * Ported from packages/grafana-data/src/transformations/transformers/calculateField.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun CalculateOptions.nameOf(sides: BinarySides): String =
    when (mode) {
        CalculateOptions.CUMULATIVE -> "cumulative ${cumulative?.run { reducer + inBrackets(field) }.orEmpty()}"
        CalculateOptions.WINDOW -> window?.run { "$windowAlignment moving $reducer${inBrackets(field)}" } ?: " moving "
        CalculateOptions.UNARY -> unary?.run { operator + inBrackets(fieldName) }.orEmpty()
        CalculateOptions.BINARY -> sides.name()
        CalculateOptions.REDUCE_ROW -> rowName()
        else -> "Template"
    }

private fun CalculateOptions.rowName(): String =
    calculationOf(reduce?.reducer ?: CalculateOptions.SUM)?.run { naming().name }.orEmpty()

private fun inBrackets(field: String): String = if (field.isEmpty()) "" else "($field)"

// The name of a variable says nothing about the values.
private fun BinarySides.name(): String {
    val texts = listOf(left.text, right.text)
    return if (texts.any { it.isEmpty() || '$' in it }) "" else "${left.text} $operator ${right.text}"
}
