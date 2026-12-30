package org.dr460nf1r3.dragoneye.core.auth.http

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.serializer
import okhttp3.HttpUrl
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.net.HttpURLConnection

/** What a server sent. The body can have a token, so this class has no text form. */
internal class Answer(
    private val address: HttpUrl,
    val status: Int,
    val body: String,
) {
    val isSuccess: Boolean
        get() = status in HttpURLConnection.HTTP_OK until HttpURLConnection.HTTP_MULT_CHOICE

    val isUnauthorized: Boolean
        get() = status == HttpURLConnection.HTTP_UNAUTHORIZED

    /** The error of a query in the body of a 400 is for the caller. */
    fun toResponse(): Outcome<ApiResponse> =
        if (isSuccess || status == HttpURLConnection.HTTP_BAD_REQUEST) {
            Outcome.Success(ApiResponse(status, body))
        } else {
            toFailure()
        }

    fun toFailure(): Outcome.Failure =
        Outcome.Failure(
            when (status) {
                in REDIRECTS -> StackError.RedirectedToLogin(address.host)
                HttpURLConnection.HTTP_FORBIDDEN -> StackError.Forbidden(message())
                HttpURLConnection.HTTP_NOT_FOUND -> StackError.NotFound
                else -> StackError.Server(status, message())
            },
        )

    fun <T> parse(format: DeserializationStrategy<T>): Outcome<T> =
        body.parseJsonOrNull(format)?.let { Outcome.Success(it) }
            ?: Outcome.Failure(StackError.Malformed("Not the expected JSON at ${address.host}${address.encodedPath}"))

    fun field(name: String): String? {
        val content = body.parseJsonOrNull(serializer<JsonObject>())
        return (content?.get(name) as? JsonPrimitive)?.contentOrNull
    }

    private fun message(): String? = MESSAGE_OF_GRAFANA_OIDC_AND_PROMETHEUS.firstNotNullOfOrNull(::field)

    private companion object {
        val REDIRECTS = HttpURLConnection.HTTP_MULT_CHOICE until HttpURLConnection.HTTP_BAD_REQUEST
        val MESSAGE_OF_GRAFANA_OIDC_AND_PROMETHEUS = listOf("message", "error_description", "error")
    }
}
