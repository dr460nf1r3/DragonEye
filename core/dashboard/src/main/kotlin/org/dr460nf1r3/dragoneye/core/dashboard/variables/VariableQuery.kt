package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.LabelQueries
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange

private val LABEL_NAMES = functionPattern("""label_names\((.*)\)""")
private val LABEL_VALUES = functionPattern("""label_values\((?:(.+),)?([^,]+)\)""")
private val METRICS = functionPattern("""metrics\((.+)\)""")
private val QUERY_RESULT = functionPattern("""query_result\((.+)\)""")
private val SAMPLE = Regex(""" \S+ \S+$""")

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
            ?: series(source, text)
    }

    private suspend fun names(
        source: String,
        query: String,
    ) = LABEL_NAMES.matchEntire(query)?.let { match ->
        match.argument(1)?.let { labels.labelsOfMetricsWith(it, profile, source, range) }
            ?: labels.names(profile = profile, source = source, match = null, range = range)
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
    ) = QUERY_RESULT.matchEntire(query)?.let { samples(source, expression = it.argument(1).orEmpty()) }

    // A query without a function gives the names of the series, without the value and the time of the sample.
    private suspend fun series(
        source: String,
        query: String,
    ): Outcome<List<String>> =
        when (val samples = samples(source, expression = query)) {
            is Outcome.Failure -> samples
            is Outcome.Success -> Outcome.Success(samples.value.map { it.replace(SAMPLE, "") })
        }

    private suspend fun samples(
        source: String,
        expression: String,
    ) = labels.result(profile = profile, source = source, expression = expression, at = range.end)

    private fun MatchResult.argument(group: Int): String? = groupValues[group].trim().ifEmpty { null }
}
