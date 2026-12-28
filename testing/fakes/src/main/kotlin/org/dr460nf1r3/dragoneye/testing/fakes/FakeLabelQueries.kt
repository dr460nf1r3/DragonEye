package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.LabelQueries
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Instant

/**
 * Records each query as the text that a variable has in Grafana, or as `series(...)`, and gives the [answer] of the
 * test for it.
 */
class FakeLabelQueries(
    var answer: suspend (String) -> Outcome<List<String>>,
) : LabelQueries {
    val queries = mutableListOf<String>()

    override suspend fun names(
        profile: Profile,
        source: String,
        match: String?,
        range: TimeRange,
    ): Outcome<List<String>> = ask("label_names(${match.orEmpty()})")

    override suspend fun values(
        profile: Profile,
        source: String,
        label: String,
        match: String?,
        range: TimeRange,
    ): Outcome<List<String>> = ask("label_values(${listOfNotNull(match, label).joinToString()})")

    override suspend fun metrics(
        profile: Profile,
        source: String,
        pattern: String,
        range: TimeRange,
    ): Outcome<List<String>> = ask("metrics($pattern)")

    override suspend fun series(
        profile: Profile,
        source: String,
        match: String,
        range: TimeRange,
    ): Outcome<List<String>> = ask("series($match)")

    override suspend fun result(
        profile: Profile,
        source: String,
        expression: String,
        at: Instant,
    ): Outcome<List<String>> = ask("query_result($expression)")

    private suspend fun ask(query: String): Outcome<List<String>> {
        queries += query
        return answer(query)
    }
}
