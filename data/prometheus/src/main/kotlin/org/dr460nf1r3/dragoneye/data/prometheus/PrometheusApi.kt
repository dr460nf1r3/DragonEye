package org.dr460nf1r3.dragoneye.data.prometheus

import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.net.URLEncoder
import java.time.Instant

/** One Prometheus behind the data source proxy of Grafana. The [source] is the UID of the data source. */
internal class PrometheusApi(
    private val http: AuthenticatedHttp,
    private val profile: Profile,
    private val source: String = profile.prometheusUid,
) {
    /** The [path] is relative to the address of Prometheus. */
    suspend fun get(
        path: String,
        query: List<Pair<String, String>> = emptyList(),
    ): Outcome<ApiResponse> = http.send(profile, ApiRequest(Method.GET, address(path), query))

    /** The expression is in the body, because it can be longer than the address that a reverse proxy accepts. */
    suspend fun query(vararg parameters: Pair<String, String>): Outcome<ApiResponse> {
        val body = RequestContent.Form(parameters.toList())
        return http.send(profile, ApiRequest(Method.POST, address("api/v1/query"), body = body))
    }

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
