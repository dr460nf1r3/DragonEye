package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.LabelQueries
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange

private val LABEL_NAMES = functionPattern("""label_names\((.*)\)""")
private val LABEL_VALUES = functionPattern("""label_values\((?:(.+),)?([^,]+)\)""")
private val METRICS = functionPattern("""metrics\((.+)\)""")
private val QUERY_RESULT = functionPattern("""query_result\((.+)\)""")

private fun functionPattern(text: String) = Regex(text, RegexOption.DOT_MATCHES_ALL)

/** Runs the query functions that the Prometheus data source of Grafana has for variables. */
internal class VariableQuery(
    private val labels: LabelQueries,
    private val profile: Profile,
    private val range: TimeRange,
) {
    suspend fun run(
        source: String,
        query: String,
    ): Outcome<List<String>> {
        val text = query.trim()
        return names(source, text)
            ?: values(source, text)
            ?: metrics(source, text)
            ?: result(source, text)
            ?: labels.series(profile = profile, source = source, match = text, range = range)
    }

    private suspend fun names(
        source: String,
        query: String,
    ) = LABEL_NAMES.matchEntire(query)?.let { match ->
        val text = match.argument(1)
        if (text == null) {
            labels.names(profile = profile, source = source, match = null, range = range)
        } else {
            labels.labelsOfMetricsWith(text = text, profile = profile, source = source, range = range)
        }
    }

    private suspend fun values(
        source: String,
        query: String,
    ) = LABEL_VALUES.matchEntire(query)?.let { match ->
        labels.values(
            profile = profile,
            source = source,
            label = match.argument(2).orEmpty(),
            match = match.argument(1),
            range = range,
        )
    }

    private suspend fun metrics(
        source: String,
        query: String,
    ) = METRICS.matchEntire(query)?.let {
        labels.metrics(profile = profile, source = source, pattern = it.argument(1).orEmpty(), range = range)
    }

    private suspend fun result(
        source: String,
        query: String,
    ) = QUERY_RESULT.matchEntire(query)?.let { match ->
        labels.result(
            profile = profile,
            source = source,
            expression = match.argument(1).orEmpty(),
            at = range.end,
        )
    }

    private fun MatchResult.argument(group: Int): String? = groupValues[group].trim().ifEmpty { null }
}
