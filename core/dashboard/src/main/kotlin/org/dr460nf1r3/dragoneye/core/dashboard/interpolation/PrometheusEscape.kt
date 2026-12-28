package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

private const val BACKSLASH = """\"""
private const val QUOTE = "\""
private val PATTERN_SIGN = Regex("""[$^*\{\}\[\]'+?.()|]""")

/**
 * The value of a variable for a PromQL expression. [StringForm] escapes more signs than Grafana.
 * Ported from `packages/grafana-prometheus/src/escaping.ts` of the Prometheus plugin 13.2.5 for
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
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
