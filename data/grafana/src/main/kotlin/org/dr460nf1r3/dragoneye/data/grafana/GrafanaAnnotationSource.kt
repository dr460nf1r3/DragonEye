package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

private const val REFERENCE = "Anno"
private val STEP = Regex("""Step:[ \t\n]*([a-zA-Z0-9_]+)""")
private val DEFAULT_STEP = 1.minutes

/** Reads the annotations that Grafana stores, and the ones that it makes from a Prometheus query. */
public class GrafanaAnnotationSource
    @Inject
    constructor(
        private val http: AuthenticatedHttp,
        private val parserThreads: ParserThreads,
        private val queries: GrafanaPanelQueries,
    ) : AnnotationSource {
        override suspend fun read(
            profile: Profile,
            request: AnnotationRequest,
        ): Outcome<List<ChartEvent.Annotation>> =
            when (val source = request.query.source) {
                is Source.ThisDashboard -> {
                    stored(
                        profile,
                        request,
                        listOf("limit" to "${source.limit}", "dashboardUID" to request.dashboardUid),
                    )
                }

                is Source.Tagged -> {
                    val filter = listOf("limit" to "${source.limit}", "matchAny" to "${source.isAnyEnough}")
                    stored(profile, request, filter + source.tags.map { "tags" to it })
                }

                is Source.Prometheus -> {
                    calculated(profile, request, source)
                }

                Source.Unsupported -> {
                    Outcome.Success(emptyList())
                }
            }

        private suspend fun calculated(
            profile: Profile,
            request: AnnotationRequest,
            source: Source.Prometheus,
        ): Outcome<List<ChartEvent.Annotation>> {
            val panel = request.toPanelRequest(source)
            return queries.answer(profile, panel).then { response ->
                parserThreads.parse {
                    QueryAnswerParser(panel.targets).parse(response).then { data ->
                        decode<QueryAnswer>(response.body, subject = "The query answer").then { answer ->
                            Outcome.Success(
                                annotationsOf(
                                    frames = data.frames,
                                    query = request.query,
                                    source = source,
                                    step = stepOf(answer),
                                ),
                            )
                        }
                    }
                }
            }
        }

        private suspend fun stored(
            profile: Profile,
            request: AnnotationRequest,
            filter: List<Pair<String, String>>,
        ): Outcome<List<ChartEvent.Annotation>> {
            val period =
                request.panel.range.run { listOf("from" to "${start.toEpochMilli()}", "to" to "${end.toEpochMilli()}") }
            return http.read(profile, ApiRequest(Method.GET, ANNOTATIONS_PATH, period + filter)).then { text ->
                parserThreads.parse {
                    decode<List<WireAnnotation>>(text, subject = "The annotations").then { annotations ->
                        Outcome.Success(annotations.map { it.toAnnotation(request.query) })
                    }
                }
            }
        }
    }

private fun AnnotationRequest.toPanelRequest(source: Source.Prometheus): PanelRequest {
    val target =
        Target(
            refId = REFERENCE,
            sourceUid = source.sourceUid,
            expression = source.expression,
            legend = null,
            isInstant = false,
            isRange = true,
            format = "time_series",
            minStep = source.step,
            model = JsonObject(mapOf("expr" to JsonPrimitive(source.expression))),
        )
    return panel.copy(targets = listOf(target))
}

// Only the data source knows the step, because it can be longer than the one of the request.
private fun stepOf(answer: QueryAnswer): Duration =
    answer.results
        ?.get(REFERENCE)
        ?.frames
        ?.firstNotNullOfOrNull { it.schema.meta?.text("executedQueryString") }
        ?.let { STEP.find(it) }
        ?.run { Duration.parseOrNull(groupValues.last()) }
        ?: DEFAULT_STEP
