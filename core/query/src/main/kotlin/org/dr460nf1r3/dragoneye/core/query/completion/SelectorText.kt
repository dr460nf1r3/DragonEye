package org.dr460nf1r3.dragoneye.core.query.completion

import org.dr460nf1r3.dragoneye.core.query.promql.Label

internal const val METRIC_NAME = "__name__"

private const val PRINTABLE = 0x20
private const val DELETE = 0x7F
private const val HEXADECIMAL = 16
private val legacyName = Regex("[a-zA-Z_:][a-zA-Z0-9_:]*")
private val escapes =
    mapOf(
        '\u0007' to "\\a",
        '\b' to "\\b",
        '\u000C' to "\\f",
        '\n' to "\\n",
        '\r' to "\\r",
        '\t' to "\\t",
        '\u000B' to "\\v",
        '\\' to "\\\\",
        '"' to "\\\"",
    )

/**
 * The selector for the series that can still match. Null if the query has neither a metric nor a label.
 *
 * Ported from
 * `packages/grafana-prometheus/src/components/monaco-query-field/monaco-completion-provider/completions.ts` of the
 * Prometheus plugin 13.2.5 of Grafana (AGPL-3.0-only).
 */
internal fun selectorOf(
    metric: String?,
    labels: List<Label>,
): String? {
    val all = labels + listOfNotNull(metric?.let { Label(name = METRIC_NAME, value = it, operator = "=") })
    val texts = all.map { "${it.name}${it.operator}\"${escaped(it.value)}\"" }
    return if (texts.isEmpty()) null else texts.joinToString(",", prefix = "{", postfix = "}")
}

/**
 * The text between two double quotes in PromQL.
 *
 * Ported from `packages/grafana-prometheus/src/escaping.ts` of the Prometheus plugin 13.2.5 of Grafana (AGPL-3.0-only).
 */
internal fun escaped(value: String): String =
    value.toList().joinToString(separator = "", transform = ::escapedCharacter)

private fun escapedCharacter(character: Char): String {
    val code = character.code
    val isControl = code < PRINTABLE || code == DELETE
    val plain = if (isControl) "\\x" + code.toString(HEXADECIMAL).padStart(2, '0') else character.toString()
    return escapes[character] ?: plain
}

/**
 * False if the name needs quotes in a query.
 *
 * Ported from `packages/grafana-prometheus/src/utf8_support.ts` of the Prometheus plugin 13.2.5 of Grafana
 * (AGPL-3.0-only).
 */
internal fun isPlainName(name: String): Boolean = legacyName.matches(name)
