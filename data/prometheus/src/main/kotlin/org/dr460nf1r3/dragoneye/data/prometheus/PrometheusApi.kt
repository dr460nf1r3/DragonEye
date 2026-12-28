package org.dr460nf1r3.dragoneye.data.prometheus

import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.then
import java.net.URLEncoder
import java.time.Instant

/**
 * One Prometheus behind the data source proxy of Grafana. The [source] is the UID of the data source. An answer never
 * leaves this class unread, so the caller cannot read it on its own thread.
 */
internal class PrometheusApi(
    private val http: AuthenticatedHttp,
    private val threads: ParserThreads,
    private val profile: Profile,
    private val source: String = profile.prometheusUid,
) {
    /** The [path] is relative to the address of Prometheus. */
    suspend fun <T> get(
        path: String,
        query: List<Pair<String, String>> = emptyList(),
        read: (ApiResponse) -> Outcome<T>,
    ): Outcome<T> = send(ApiRequest(Method.GET, address(path), query), read)

    /** The expression is in the body, because it can be longer than the address that a reverse proxy accepts. */
    suspend fun <T> query(
        vararg parameters: Pair<String, String>,
        read: (ApiResponse) -> Outcome<T>,
    ): Outcome<T> = post("api/v1/query", parameters.toList(), read)

    /** A value for each step of a period. */
    suspend fun <T> rangeQuery(
        parameters: List<Pair<String, String>>,
        read: (ApiResponse) -> Outcome<T>,
    ): Outcome<T> = post("api/v1/query_range", parameters, read)

    private suspend fun <T> post(
        path: String,
        parameters: List<Pair<String, String>>,
        read: (ApiResponse) -> Outcome<T>,
    ): Outcome<T> = send(ApiRequest(Method.POST, address(path), body = RequestContent.Form(parameters)), read)

    private suspend fun <T> send(
        request: ApiRequest,
        read: (ApiResponse) -> Outcome<T>,
    ): Outcome<T> = http.send(profile, request).then { response -> threads.parse { read(response) } }

    private fun address(path: String) = "/api/datasources/proxy/uid/${segment(source)}/$path"

    companion object {
        /** The parameters for the names of series with samples in the [range]. */
        fun filterOf(
            match: String?,
            range: TimeRange,
        ): List<Pair<String, String>> {
            val period = listOf("start" to range.start.epochSecond.toString(), "end" to roundedUp(range.end))
            return period + listOfNotNull(match?.let { "match[]" to it })
        }

        fun roundedUp(time: Instant): String = (time.epochSecond + if (time.nano > 0) 1 else 0).toString()

        fun segment(text: String): String =
            URLEncoder.encode(text, Charsets.UTF_8).replace(oldValue = "+", newValue = "%20")
    }
}
