package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

private const val BACKSLASH = """\"""
private const val QUOTE = "\""
private val PATTERN_SIGN = Regex("""[$^*{}\[\]'+?.()|]""")

/** The value of a variable for a PromQL expression. */
internal fun promqlText(
    value: ReferencedValue,
    form: StringForm,
): String =
    value.partOfQuery ?: if (value.isPattern) {
        alternatives(value.values.map { form.protect(escapePrometheusPattern(it)) })
    } else {
        value.joined { form.protect(escapePrometheusString(it)) }
    }

private fun escapePrometheusString(value: String): String =
    value.replace(BACKSLASH, newValue = """\\""").replace(QUOTE, newValue = """\$QUOTE""")

// The pattern is inside a string of the expression, so each backslash of the pattern needs one for the string.
private fun escapePrometheusPattern(value: String): String {
    val withoutQuotes = value.replace(BACKSLASH, newValue = """\\\\""").replace(QUOTE, newValue = """\\\$QUOTE""")
    return PATTERN_SIGN.replace(withoutQuotes) { sign -> """\\""" + sign.value }
}
