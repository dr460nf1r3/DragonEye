package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

private const val BACKSLASH = """\"""
private const val QUOTE = "\""
private const val STRING_BACKSLASH = """\\"""
private const val PATTERN_BACKSLASH = """\\\\"""
private const val ESCAPED_QUOTE = """\$QUOTE"""
private val PATTERN_SIGN = Regex("""[$^*\{\}\[\]+?.()|]""")

/**
 * The value of a variable for a LogQL expression. Grafana does not escape the value of a variable with one choice, and
 * never escapes a quote. The app does both outside of a raw string, or the value could end its string.
 * Ported from interpolateQueryExpr in src/datasource.ts of the Loki plugin 13.2.5 of Grafana (AGPL-3.0-only).
 */
internal fun lokiText(
    value: ReferencedValue,
    form: StringForm,
): String {
    val backslash = if (value.isPattern) PATTERN_BACKSLASH else STRING_BACKSLASH
    val texts =
        value.values.map { text ->
            val quoted =
                when {
                    form != StringForm.RAW -> text.escaped(backslash)
                    value.isPattern -> text.replace(BACKSLASH, newValue = PATTERN_BACKSLASH)
                    else -> text
                }
            form.protect(if (value.isPattern) quoted.withPatternSigns() else quoted)
        }
    return value.partOfQuery ?: texts.joinToString(if (value.isPattern) "|" else ",")
}

private fun String.escaped(backslash: String): String =
    replace(BACKSLASH, newValue = backslash).replace(QUOTE, newValue = ESCAPED_QUOTE)

// The pattern is in a string of the expression, so each backslash of the pattern needs one for the string.
private fun String.withPatternSigns(): String = PATTERN_SIGN.replace(this) { sign -> """\\""" + sign.value }
