package org.dr460nf1r3.dragoneye.data.loki

import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.pathSegment
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange

/** The stream labels of a Loki and their values. */
internal class LokiLabels(
    private val http: AuthenticatedHttp,
    private val threads: ParserThreads,
) {
    suspend fun names(
        profile: Profile,
        source: String,
        range: TimeRange,
        selector: String? = null,
    ): Outcome<List<String>> = api(profile, source).read("labels", range, selector)

    suspend fun values(
        profile: Profile,
        source: String,
        label: String,
        range: TimeRange,
        selector: String? = null,
    ): Outcome<List<String>> = api(profile, source).read("label/${pathSegment(label)}/values", range, selector)

    private fun api(
        profile: Profile,
        source: String,
    ) = LokiApi(http = http, threads = threads, profile = profile, source = source)

    private suspend fun LokiApi.read(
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
}
