package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.FreeQueries
import org.dr460nf1r3.dragoneye.core.dashboard.model.FreeQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.LokiOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ofWrite
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

private const val REF_ID = "A"

public class GrafanaFreeQueries
    @Inject
    constructor(
        private val http: AuthenticatedHttp,
        private val parserThreads: ParserThreads,
    ) : FreeQueries {
        // The client sends the request again only after a 401, and Grafana then refused the login before the query.
        override suspend fun run(
            profile: Profile,
            query: FreeQuery,
        ): Outcome<PanelData> {
            val own =
                ownFields(
                    refId = REF_ID,
                    sourceUid = query.source.uid,
                    intervalMilliseconds = query.intervalMilliseconds,
                    maxDataPoints = query.maxDataPoints,
                )
            val request = queryRequest(listOf(JsonObject(query.model + own)), query.range, isRead = false)
            return http.send(profile, request).then { response ->
                parserThreads.parse { QueryAnswerParser(listOf(targetOf(query))).parse(response) }.ofWrite()
            }
        }

        // The parser puts the labels of a series into columns only for this format.
        private fun targetOf(query: FreeQuery) =
            Target(
                refId = REF_ID,
                sourceUid = query.source.uid,
                expression = "",
                legend = null,
                isInstant = false,
                isRange = true,
                format = "table",
                minStep = null,
                model = query.model,
                loki = LokiOptions(maxLines = query.maxDataPoints).takeIf { query.source.type == "loki" },
                sourceType = query.source.type,
            )
    }
