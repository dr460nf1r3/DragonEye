package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

private const val COMMENT = '#'
private const val QUOTES = "\"'`#"

private val FORMS = mapOf('`' to StringForm.RAW, '\'' to StringForm.SINGLE)

/** A piece of a PromQL or LogQL expression. The quotes around a value decide which escapes it can have. */
internal data class ExpressionPart(
    val text: String,
    val form: StringForm,
)

/** The parts of the [expression] as its author wrote it. A reference can have quotes of its own. */
internal fun partsOf(expression: String): List<ExpressionPart> {
    val parts = mutableListOf<ExpressionPart>()
    var open: Char? = null
    var start = 0
    var index = 0
    while (index < expression.length) {
        val sign = expression[index]
        val next = if (open == null) sign.takeIf { it in QUOTES } else open.takeUnless { it.endsWith(sign) }
        if (formIn(open) != formIn(next)) {
            parts += ExpressionPart(expression.substring(start until index), formIn(open))
            start = index
        }
        val isEscape = sign == '\\' && open in listOf('"', '\'')
        open = next
        index += referenceLength(expression, index) ?: if (isEscape) 2 else 1
    }
    return parts + ExpressionPart(expression.substring(start), formIn(open))
}

private fun formIn(quote: Char?): StringForm = FORMS[quote] ?: StringForm.QUOTED

private fun Char.endsWith(sign: Char): Boolean = if (this == COMMENT) sign == '\n' else sign == this
