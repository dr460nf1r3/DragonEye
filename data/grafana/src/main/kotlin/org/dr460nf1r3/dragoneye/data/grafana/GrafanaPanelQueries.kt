package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.dashboard.PanelQueries
import org.dr460nf1r3.dragoneye.core.dashboard.model.LokiOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

/** Sends all queries of a panel in one request, because an expression uses the results of the other queries. */
public class GrafanaPanelQueries
    @Inject
    constructor(
        private val http: AuthenticatedHttp,
        private val parserThreads: ParserThreads,
    ) : PanelQueries {
        override suspend fun run(
            profile: Profile,
            request: PanelRequest,
        ): Outcome<PanelData> {
            if (request.targets.isEmpty()) return Outcome.Success(PanelData(emptyList(), emptyMap()))
            return answer(profile, request).then { response ->
                parserThreads.parse { QueryAnswerParser(request.targets).parse(response) }
            }
        }

        internal suspend fun answer(
            profile: Profile,
            request: PanelRequest,
        ): Outcome<ApiResponse> {
            val content = RequestContent.Json(bodyOf(request).toString())
            val call =
                ApiRequest(
                    method = ApiRequest.Method.POST,
                    path = "/api/ds/query",
                    body = content,
                    isRead = true,
                )
            return http.send(profile, call)
        }

        private fun bodyOf(request: PanelRequest): JsonObject =
            JsonObject(
                mapOf(
                    "queries" to JsonArray(request.targets.map { queryOf(it, request) }),
                    "from" to
                        JsonPrimitive(
                            request.range.start
                                .toEpochMilli()
                                .toString(),
                        ),
                    "to" to
                        JsonPrimitive(
                            request.range.end
                                .toEpochMilli()
                                .toString(),
                        ),
                ),
            )

        private fun queryOf(
            target: Target,
            request: PanelRequest,
        ): JsonObject {
            val common =
                mapOf(
                    "refId" to JsonPrimitive(target.refId),
                    "datasource" to JsonObject(mapOf("uid" to JsonPrimitive(target.sourceUid))),
                    "intervalMs" to JsonPrimitive(request.intervalMilliseconds),
                    "maxDataPoints" to JsonPrimitive(request.maxDataPoints),
                )
            val loki = target.loki
            val resolved =
                when {
                    target.isServerExpression -> resolvedCalculation(target)
                    loki != null -> resolvedLogQuery(target, loki)
                    "expr" in target.model -> resolvedOptions(target, request)
                    else -> emptyMap()
                }
            val groups = JsonArray(target.groups.map(::JsonPrimitive))
            val grouped = if (groups.isEmpty()) emptyMap() else mapOf("groupByKeys" to groups)
            return JsonObject(target.model + common + resolved + grouped)
        }

        private fun resolvedCalculation(target: Target): Map<String, JsonElement> =
            mapOf(
                "expression" to JsonPrimitive(target.expression),
                "window" to JsonPrimitive(target.resampleWindow.orEmpty()),
            )

        // Loki would write the automatic legend as it is, so the app makes these names.
        private fun resolvedLogQuery(
            target: Target,
            options: LokiOptions,
        ): Map<String, JsonElement> =
            mapOf(
                "expr" to JsonPrimitive(target.expression),
                "legendFormat" to JsonPrimitive(target.legend?.takeUnless { it == AUTOMATIC_LEGEND }.orEmpty()),
                "queryType" to JsonPrimitive(if (target.isInstant) "instant" else "range"),
                "maxLines" to JsonPrimitive(options.maxLines),
                "step" to JsonPrimitive(target.minStep),
            )

        // The model still has the variables. An exemplar is not a sample, and a graph would draw it as one.
        private fun resolvedOptions(
            target: Target,
            request: PanelRequest,
        ): Map<String, JsonElement> =
            mapOf(
                "expr" to JsonPrimitive(target.expression),
                "legendFormat" to JsonPrimitive(target.legend.orEmpty()),
                "instant" to JsonPrimitive(target.isInstant),
                "range" to JsonPrimitive(target.isRange),
                "format" to JsonPrimitive(target.format),
                "interval" to JsonPrimitive(target.minStep.orEmpty()),
                "exemplar" to JsonPrimitive(value = false),
                "utcOffsetSec" to
                    JsonPrimitive(
                        request.zone.rules
                            .getOffset(request.range.end)
                            .totalSeconds,
                    ),
            )
    }
