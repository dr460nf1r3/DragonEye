package org.dr460nf1r3.dragoneye.data.prometheus

import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.pathSegment
import org.dr460nf1r3.dragoneye.core.dashboard.LabelQueries
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Instant
import javax.inject.Inject

/** Asks Prometheus through the data source proxy of Grafana. */
public class ProxyLabelQueries
    @Inject
    constructor(
        private val http: AuthenticatedHttp,
        private val threads: ParserThreads,
    ) : LabelQueries {
        override suspend fun names(
            profile: Profile,
            source: String,
            match: String?,
            range: TimeRange,
        ): Outcome<List<String>> = readNames(api(profile, source), "labels", PrometheusApi.filterOf(match, range))

        override suspend fun values(
            profile: Profile,
            source: String,
            label: String,
            match: String?,
            range: TimeRange,
        ): Outcome<List<String>> =
            readNames(
                api(profile, source),
                "label/${pathSegment(label)}/values",
                PrometheusApi.filterOf(match, range),
            )

        /** Grafana also uses the pattern as it is, so a dashboard already has the escapes of PromQL in it. */
        override suspend fun metrics(
            profile: Profile,
            source: String,
            pattern: String,
            range: TimeRange,
        ): Outcome<List<String>> =
            values(
                profile = profile,
                source = source,
                label = "__name__",
                match = "{__name__=~\"$pattern\"}",
                range = range,
            )

        override suspend fun series(
            profile: Profile,
            source: String,
            match: String,
            range: TimeRange,
        ): Outcome<List<String>> =
            api(profile, source)
                .get("api/v1/series", PrometheusApi.filterOf(match, range), PrometheusAnswerParser::series)

        override suspend fun result(
            profile: Profile,
            source: String,
            expression: String,
            at: Instant,
        ): Outcome<List<String>> =
            api(profile, source)
                .query(
                    parameters = listOf("query" to expression, "time" to PrometheusApi.roundedUp(at)),
                    read = PrometheusAnswerParser::samples,
                )

        private fun api(
            profile: Profile,
            source: String,
        ) = PrometheusApi(http = http, threads = threads, profile = profile, source = source)

        private suspend fun readNames(
            api: PrometheusApi,
            endpoint: String,
            filter: List<Pair<String, String>>,
        ): Outcome<List<String>> = api.get("api/v1/$endpoint", filter, PrometheusAnswerParser::names)
    }
