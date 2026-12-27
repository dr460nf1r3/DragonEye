package org.dr460nf1r3.dragoneye.data.prometheus

import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.dashboard.LabelQueries
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.then
import java.net.URLEncoder
import java.time.Instant
import javax.inject.Inject

/** Asks Prometheus through the data source proxy of Grafana. */
public class ProxyLabelQueries
    @Inject
    constructor(
        private val http: AuthenticatedHttp,
    ) : LabelQueries {
        override suspend fun names(
            profile: Profile,
            source: String,
            match: String?,
            range: TimeRange,
        ): Outcome<List<String>> = readNames(profile, pathOf(source, "labels"), filterOf(match, range))

        override suspend fun values(
            profile: Profile,
            source: String,
            label: String,
            match: String?,
            range: TimeRange,
        ): Outcome<List<String>> =
            readNames(profile, pathOf(source, "label/${segment(label)}/values"), filterOf(match, range))

        /** Grafana also uses the pattern as it is, so a dashboard already has the escapes of PromQL in it. */
        override suspend fun metrics(
            profile: Profile,
            source: String,
            pattern: String,
        ): Outcome<List<String>> =
            readNames(profile, pathOf(source, "label/__name__/values"), listOf(SELECTOR to "{__name__=~\"$pattern\"}"))

        override suspend fun result(
            profile: Profile,
            source: String,
            expression: String,
            at: Instant,
        ): Outcome<List<String>> {
            val body = RequestContent.Form(listOf("query" to expression, "time" to roundedUp(at)))
            return http
                .send(profile, ApiRequest(Method.POST, pathOf(source, "query"), body = body))
                .then(PrometheusAnswerParser::samples)
        }

        private suspend fun readNames(
            profile: Profile,
            path: String,
            filter: List<Pair<String, String>>,
        ): Outcome<List<String>> =
            http.send(profile, ApiRequest(Method.GET, path, filter)).then(PrometheusAnswerParser::names)

        private fun filterOf(
            match: String?,
            range: TimeRange,
        ): List<Pair<String, String>> {
            val period = listOf("start" to range.start.epochSecond.toString(), "end" to roundedUp(range.end))
            return period + listOfNotNull(match?.let { SELECTOR to it })
        }

        private fun roundedUp(time: Instant) = (time.epochSecond + if (time.nano > 0) 1 else 0).toString()

        private fun pathOf(
            source: String,
            endpoint: String,
        ) = "/api/datasources/proxy/uid/${segment(source)}/api/v1/$endpoint"

        private fun segment(text: String) =
            URLEncoder.encode(text, Charsets.UTF_8).replace(oldValue = "+", newValue = "%20")

        private companion object {
            const val SELECTOR = "match[]"
        }
    }
