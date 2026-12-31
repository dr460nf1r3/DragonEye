package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.tool.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.NOW
import org.dr460nf1r3.dragoneye.core.assistant.tool.POSSIBLE_EFFECT
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.TIME_MEANING
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolAnswer
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.assistant.tool.forModel
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.assistant.tool.periodOf
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.FreeQueries
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.FreeQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.hasFreeQueries
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.time.Duration

internal class QueryDataSource(
    private val catalog: DashboardCatalog,
    private val queries: FreeQueries,
    private val moments: Moments,
) : Tool<QueryDataSource.Input>(
        ToolName.QUERY_DATA_SOURCE,
        Input.serializer(),
        "Runs one query in the own language of a data source and gives the result as a table. Nobody confirms it, so " +
            "send only a query that reads, with a limit for the rows. For metrics and logs of the profile, use " +
            "query_metrics and query_logs. find_dashboards gives the queries of existing panels as a pattern.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall {
        val model = withoutReference(input.query)
        val range = moments.periodOf(TimeWindow(from = input.from, to = input.to))
        val source = sourceOf(profile, input.source)
        val query =
            FreeQuery(
                source = source,
                model = model,
                range = range,
                intervalMilliseconds =
                    (Duration.between(range.start, range.end).toMillis() / AssistantLimits.POINTS)
                        .coerceAtLeast(SHORTEST_INTERVAL),
                maxDataPoints = AssistantLimits.POINTS,
            )
        return PreparedCall(query = model.toString(), source = source.name) { run(profile, query) }
    }

    private suspend fun sourceOf(
        profile: Profile,
        uid: String,
    ): DataSource =
        catalog
            .dataSources(profile)
            .orFail()
            .find { it.uid == uid && it.hasFreeQueries }
            ?: fail("The app sends no free query to `${shortLine(uid)}`. list_data_sources gives the possible ones.")

    private suspend fun run(
        profile: Profile,
        query: FreeQuery,
    ): ToolAnswer {
        val limit = AssistantLimits.FREE_QUERY_TIME
        val outcome =
            withTimeoutOrNull(limit.toMillis()) { queries.run(profile, query) }
                ?: fail("Grafana did not answer in ${limit.seconds} seconds. $POSSIBLE_EFFECT")
        return when (outcome) {
            is Outcome.Success -> FrameText(moments).answer(outcome.value, isTable = true)
            is Outcome.Failure -> fail(reasonOf(outcome.error))
        }
    }

    // A server can also fail after the data source has the query.
    private fun reasonOf(error: StackError): String {
        val isLost = error == StackError.AnswerLost
        val reason = if (isLost) "The answer was lost, or it was too large." else error.forModel()
        return if (isLost || error is StackError.Server) "$reason $POSSIBLE_EFFECT" else reason
    }

    @Serializable
    data class Input(
        @Meaning("The UID of the data source from list_data_sources.")
        val source: String,
        @Meaning(
            """The query as Grafana expects it for this type, for example `{"rawSql": "SELECT 1"}` for an SQL """ +
                "database. The app adds the data source, `refId` and the interval.",
        )
        val query: JsonObject,
        @Meaning(TIME_MEANING)
        val from: String = LAST_HOUR,
        @Meaning(TIME_MEANING)
        val to: String = NOW,
    )

    private companion object {
        const val SHORTEST_INTERVAL = 1_000L
    }
}
