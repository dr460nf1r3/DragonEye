package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import java.time.ZoneId

// A name, or a number that can have a unit. Such a value is one word of a query, whatever is around it.
private val WORD = Regex("""[A-Za-z_][A-Za-z0-9_:]*|[0-9]+(\.[0-9]+)?([A-Za-z][A-Za-z0-9]*)?""")

internal val ReferencedValue.isWord: Boolean
    get() = options.all { WORD.matches(it.value) && WORD.matches(it.text) }

/**
 * Writes a query. A free value never changes the structure of the query: in a string it gets all escapes of the string,
 * and outside of one it can only be a word. A word such as `unless` or `inf` can still change the result. The [refused]
 * variables have another value there.
 */
internal class QueryWriter(
    private val language: QueryLanguage,
    zone: ZoneId,
) : TextWriter({ language.format(it, StringForm.QUOTED) }, zone) {
    private val place = QueryPlace(language)
    private val names = mutableSetOf<String>()

    val refused: Set<String> get() = names

    override fun write(text: String) {
        super.write(text)
        place.pass(text)
    }

    override fun textOf(
        value: ReferencedValue,
        reference: Reference,
    ): String {
        val around = place.form ?: StringForm.QUOTED.takeIf { place.isInLine }
        val formatted = reference.format?.let { formatted(value, it, zone) }
        return when {
            !value.isFree -> formatted ?: language.format(value, around ?: StringForm.QUOTED)
            around == null -> wordOf(value, formatted ?: language.format(value, StringForm.QUOTED), reference)
            formatted == null && !value.isExpression -> freeText(value, around)
            else -> around.escape(formatted ?: value.values.single())
        }
    }

    // An address can have the values of all variables.
    override fun addressOf(
        text: String,
        reference: Reference,
    ): String =
        textOf(ReferencedValue.single(reference.name, value = text).copy(isFree = true), reference.copy(format = null))

    // The languages of the data sources have their own escapes for a value without a format.
    private fun freeText(
        value: ReferencedValue,
        form: StringForm,
    ): String =
        when (language) {
            QueryLanguage.PROMQL, QueryLanguage.LOGQL -> language.format(value, form)
            QueryLanguage.MATH, QueryLanguage.SQL -> form.escape(language.format(value, form))
        }

    // A comment has no strings, so a quote does not keep a sign from ending it. Only a word is safe there.
    private fun wordOf(
        value: ReferencedValue,
        text: String,
        reference: Reference,
    ): String {
        val isWhole = value.isExpression && text == value.values.single()
        val isQuoted = reference.format?.let(ValueFormat::isQuoted) == true
        val isAllowed = if (place.isInComment) value.isWord else value.isWord || isWhole || isQuoted
        return if (isAllowed) text else "".also { names += value.name }
    }
}
