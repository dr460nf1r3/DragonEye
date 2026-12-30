package org.dr460nf1r3.dragoneye.data.loki

import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.proxyPath
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.then

/** The header keeps the structured metadata apart from the labels of the stream. */
internal fun lokiRequest(
    source: String,
    endpoint: String,
    query: List<Pair<String, String>>,
): ApiRequest =
    ApiRequest(
        method = ApiRequest.Method.GET,
        path = proxyPath(source, path = "loki/api/v1/$endpoint"),
        query = query,
        headers = mapOf("X-Loki-Response-Encoding-Flags" to "categorize-labels"),
    )

/**
 * One Loki behind the data source proxy of Grafana, which only permits GET. The [source] is the UID of the data source.
 * An answer never leaves this class unread, so the caller cannot read it on its own thread.
 */
internal class LokiApi(
    private val http: AuthenticatedHttp,
    private val threads: ParserThreads,
    private val profile: Profile,
    private val source: String,
) {
    /** Loki searches only the last hours if a request has no [range]. The text form of a time has all nanoseconds. */
    suspend fun <T> get(
        endpoint: String,
        range: TimeRange,
        parameters: List<Pair<String, String>>,
        read: (ApiResponse) -> Outcome<T>,
    ): Outcome<T> {
        val period = listOf("start" to range.start.toString(), "end" to range.end.toString())
        val request = lokiRequest(source, endpoint, period + parameters)
        return http.send(profile, request).then { response -> threads.parse { read(response) } }
    }
}
