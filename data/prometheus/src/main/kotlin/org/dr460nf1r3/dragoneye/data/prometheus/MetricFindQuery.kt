package org.dr460nf1r3.dragoneye.data.prometheus

import org.dr460nf1r3.dragoneye.core.dashboard.SourceVariables
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

private const val METRIC_NAME = "__name__"
private const val EMPTY_SELECTOR = "{}"
private val LABEL_NAMES = functionPattern("""label_names\((.*)\)""")
private val LABEL_VALUES = functionPattern("""label_values\((?:(.+),)?([^,]+)\)""")
private val METRICS = functionPattern("""metrics\((.+)\)""")
private val QUERY_RESULT = functionPattern("""query_result\((.+)\)""")
private val WITHOUT_ARGUMENT = setOf("label_values()", "metrics()", "query_result()")

private fun functionPattern(text: String) = Regex(text, RegexOption.DOT_MATCHES_ALL)

/**
 * Runs the functions that a query of a variable can have.
 * Ported from `packages/grafana-prometheus/src/metric_find_query.ts` of the Prometheus plugin 13.2.5 for
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class MetricFindQuery(
    private val labels: ProxyLabelQueries,
    private val profile: Profile,
    private val query: SourceVariables.Query,
) {
    private val source = query.source
    private val range = query.range

    suspend fun run(): Outcome<List<String>> {
        val text = query.text.trim()
        return if (text in WITHOUT_ARGUMENT) {
            Outcome.Success(emptyList())
        } else {
            names(text)
                ?: values(text)
                ?: metrics(text)
                ?: result(text)
                ?: labels.series(profile = profile, source = source, match = text, range = range)
        }
    }

    private suspend fun names(text: String) =
        LABEL_NAMES.matchEntire(text)?.argument(1)?.let { labelsOfMetricsWith(it) }
            ?: if (LABEL_NAMES.matches(text)) {
                labels.names(profile = profile, source = source, matches = emptyList(), range = range)
            } else {
                null
            }

    private suspend fun labelsOfMetricsWith(text: String) =
        labels
            .names(profile = profile, source = source, matches = listOf("{$METRIC_NAME=~\".*$text.*\"}"), range = range)
            .then { Outcome.Success(it - METRIC_NAME) }

    private suspend fun values(text: String) =
        LABEL_VALUES.matchEntire(text)?.let { match ->
            labels.values(
                profile = profile,
                source = source,
                label = match.argument(2).orEmpty(),
                matches =
                    listOfNotNull(
                        match.argument(1)?.takeIf { it.filterNot(Char::isWhitespace) != EMPTY_SELECTOR },
                    ),
                range = range,
            )
        }

    private suspend fun metrics(text: String) =
        METRICS.matchEntire(text)?.let {
            labels.metrics(profile = profile, source = source, pattern = it.argument(1).orEmpty(), range = range)
        }

    private suspend fun result(text: String) =
        QUERY_RESULT.matchEntire(text)?.let { match ->
            labels.result(
                profile = profile,
                source = source,
                expression = match.argument(1).orEmpty(),
                at = range.end,
            )
        }

    private fun MatchResult.argument(group: Int): String? = groupValues[group].trim().ifEmpty { null }
}
