package org.dr460nf1r3.dragoneye.data.grafana

private val NAME = Regex("""\{\{[ \t\n\f\r]*(.+?)[ \t\n\f\r]*\}\}""")

/**
 * Puts the [labels] into a text such as `{{job}} is down`. A name without a value stays, without its braces.
 * Ported from `packages/grafana-data/src/utils/legend.ts` of Grafana 13.4.0 (Apache-2.0).
 */
internal fun renderLegendFormat(
    text: String,
    labels: Map<String, String>,
): String =
    NAME.replace(text) { match ->
        val name = match.groupValues.last()
        labels[name].orEmpty().ifEmpty { name }
    }
