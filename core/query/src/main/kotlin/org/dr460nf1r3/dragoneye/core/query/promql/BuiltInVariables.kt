package org.dr460nf1r3.dragoneye.core.query.promql

private val replacements =
    listOf(
        "\$__interval_ms" to "79_999_999_999",
        "\$__interval" to "711_999_999",
        "\$__rate_interval" to "7999799979997999",
        "\$__range_ms" to "722_999_999",
        "\$__range_s" to "79_299_999",
        "\$__range" to "7999_999",
    )

/**
 * Writes a number of the same length for each variable of Grafana, because the grammar has no variables.
 * Ported from `packages/grafana-prometheus/src/querybuilder/parsingUtils.ts` of the Prometheus plugin 13.2.5 of
 * Grafana (AGPL-3.0-only).
 */
internal fun numbersForVariables(query: String): String =
    replacements.fold(query) { text, (variable, number) -> text.replace(oldValue = variable, newValue = number) }
