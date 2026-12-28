package org.dr460nf1r3.dragoneye.data.loki

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.pathSegment
import org.dr460nf1r3.dragoneye.core.logs.LogPage
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

/** Asks Loki through the data source proxy of Grafana. */
public class ProxyLogSource
    @Inject
    constructor(
        private val http: AuthenticatedHttp,
        private val threads: ParserThreads,
    ) : LogSource {
        /** Loki refuses a limit that is too large, and names the largest one. */
        override fun lines(
            profile: Profile,
            query: LogQuery,
        ): Flow<Outcome<LogPage>> =
            flow {
                val api = api(profile, query.source)
                val page = api.page(query)
                val permitted = page.permittedLimit()?.takeIf { it in 1 until query.limit }
                emit(if (permitted == null) page else api.page(query.copy(limit = permitted)))
            }

        override suspend fun labelNames(
            profile: Profile,
            source: String,
            range: TimeRange,
            selector: String?,
        ): Outcome<List<String>> = api(profile, source).names("labels", range, selector)

        override suspend fun labelValues(
            profile: Profile,
            source: String,
            label: String,
            range: TimeRange,
            selector: String?,
        ): Outcome<List<String>> = api(profile, source).names("label/${pathSegment(label)}/values", range, selector)

        private fun api(
            profile: Profile,
            source: String,
        ) = LokiApi(http = http, threads = threads, profile = profile, source = source)

        private suspend fun LokiApi.page(query: LogQuery): Outcome<LogPage> =
            get(
                endpoint = "query_range",
                range = query.range,
                parameters =
                    listOf(
                        "query" to query.expression,
                        "limit" to query.limit.toString(),
                        "direction" to "backward",
                    ),
                read = LokiAnswerParser::lines,
            ).then { lines -> Outcome.Success(LogPage(lines, query.limit)) }

        private suspend fun LokiApi.names(
            endpoint: String,
            range: TimeRange,
            selector: String?,
        ): Outcome<List<String>> =
            get(
                endpoint = endpoint,
                range = range,
                parameters = listOfNotNull(selector?.let { "query" to it }),
                read = LokiAnswerParser::names,
            )

        private fun Outcome<*>.permittedLimit(): Int? {
            val problem = (this as? Outcome.Failure)?.error as? StackError.QueryFailed
            val refusal = LIMIT_EXCEEDED.find(problem?.message.orEmpty())
            return refusal?.run { groupValues.last().toIntOrNull() }
        }

        private companion object {
            val LIMIT_EXCEEDED = Regex("""max_entries_limit[a-z_]* \([0-9]+ > ([0-9]+)\)""")
        }
    }
