package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.fields.numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column

private val LEADING_INTEGER = Regex("""[ \t\r\n]*([+-]?[0-9]+).*""", RegexOption.DOT_MATCHES_ALL)
private val LEADING_NUMBER =
    Regex("""[ \t\r\n]*([+-]?(?:[0-9]+\.?[0-9]*|\.[0-9]+)(?:[eE][+-]?[0-9]+)?).*""", RegexOption.DOT_MATCHES_ALL)
private val NUMBER = Regex("""[+-]?(?:[0-9]+\.?[0-9]*|\.[0-9]+)(?:[eE][+-]?[0-9]+)?""")

/** What `parseInt` of JavaScript gives, or null for NaN. */
internal fun leadingInteger(text: String): Long? =
    LEADING_INTEGER.matchEntire(text)?.run { groupValues[1].toLongOrNull() }

/** What `parseFloat` of JavaScript gives, or null for NaN. */
internal fun leadingNumber(text: String): Double? = LEADING_NUMBER.matchEntire(text)?.run { groupValues[1].toDouble() }

/** What `Number` of JavaScript gives, so an empty text is 0 and a text with other signs is NaN. */
internal fun scriptNumber(text: String): Double {
    val trimmed = text.trim()
    return when {
        trimmed.isEmpty() -> 0.0
        NUMBER.matches(trimmed) -> trimmed.toDouble()
        else -> trimmed.toDoubleOrNull()?.takeIf(Double::isInfinite) ?: Double.NaN
    }
}

internal fun JsonPrimitive.number(): Double = booleanOrNull.takeUnless { isString }?.number() ?: scriptNumber(content)

private fun Boolean.number() = if (this) 1.0 else 0.0

/** The values as `Number` of JavaScript gives them. Null stays null. */
internal fun Column.scriptNumbers(): List<Double?> =
    when (this) {
        is Column.Numbers, is Column.Times -> numbers()
        is Column.Texts -> values.map { it?.let(::scriptNumber) }
        is Column.Booleans -> values.map { it?.number() }
        is Column.Nested -> values.map { cell -> cell?.let { Double.NaN } }
    }
