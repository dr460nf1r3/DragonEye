package org.dr460nf1r3.dragoneye.data.loki

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformWhile
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedStream
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.logs.LogPage
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.logs.LogTail
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.then
import java.time.Instant
import javax.inject.Inject

/** Asks Loki through the data source proxy of Grafana. */
public class ProxyLogSource
    @Inject
    constructor(
        private val http: AuthenticatedHttp,
        private val stream: AuthenticatedStream,
        private val threads: ParserThreads,
    ) : LogSource {
        private val labels = LokiLabels(http, threads)

        /** Loki refuses a limit that is too large, and names the largest one. */
        override fun lines(
            profile: Profile,
            query: LogQuery,
        ): Flow<Outcome<LogPage>> =
            flow {
                val api = LokiApi(http = http, threads = threads, profile = profile, source = query.source)
                val page = api.page(query)
                val permitted = page.permittedLimit()?.takeIf { it in 1 until query.limit }
                emit(if (permitted == null) page else api.page(query.copy(limit = permitted)))
            }

        /** A message that is not from Loki also ends the tail. */
        override fun tail(
            profile: Profile,
            source: String,
            expression: String,
            since: Instant,
        ): Flow<LogTail> {
            val query = listOf("query" to expression, "start" to since.toString())
            val events = stream.open(profile, lokiRequest(source, "tail", query))
            return events.map { threads.parse { TailParser.read(it) } }.transformWhile { part ->
                emit(part)
                part !is LogTail.Ended
            }
        }

        override suspend fun labelNames(
            profile: Profile,
            source: String,
            range: TimeRange,
            selector: String?,
        ): Outcome<List<String>> = labels.names(profile = profile, source = source, range = range, selector = selector)

        override suspend fun labelValues(
            profile: Profile,
            source: String,
            label: String,
            range: TimeRange,
            selector: String?,
        ): Outcome<List<String>> =
            labels.values(profile = profile, source = source, label = label, range = range, selector = selector)

        private suspend fun LokiApi.page(query: LogQuery): Outcome<LogPage> =
            get(
                endpoint = "query_range",
                range = query.range,
                parameters =
                    listOf(
                        "query" to query.expression,
                        "limit" to query.limit.toString(),
                        "direction" to query.direction.name.lowercase(),
                    ),
                read = LokiAnswerParser::lines,
            ).then { lines -> Outcome.Success(LogPage(lines, query.limit)) }

        private fun Outcome<*>.permittedLimit(): Int? {
            val problem = (this as? Outcome.Failure)?.error as? StackError.QueryFailed
            val refusal = LIMIT_EXCEEDED.find(problem?.message.orEmpty())
            return refusal?.run { groupValues.last().toIntOrNull() }
        }

        private companion object {
            val LIMIT_EXCEEDED = Regex("""max_entries_limit[a-z_]* \([0-9]+ > ([0-9]+)\)""")
        }
    }
