package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isNestedTooDeep
import org.dr460nf1r3.dragoneye.core.model.then
import java.net.URLEncoder

private const val BAD_REQUEST = 400

internal val tolerantJson: Json = Json { ignoreUnknownKeys = true }

internal val ApiResponse.isRefused: Boolean
    get() = status == BAD_REQUEST

/** Gives the text of an answer. A 400 is an error here, because only the answer to a query has a result in it. */
internal suspend fun AuthenticatedHttp.read(
    profile: Profile,
    request: ApiRequest,
): Outcome<String> =
    send(profile, request).then { response ->
        if (response.isRefused) Outcome.Failure(refusal(response)) else Outcome.Success(response.body)
    }

/** The reason that Grafana gives when it does not accept a request. */
internal fun refusal(response: ApiResponse): StackError.Server {
    val message = decode<JsonObject>(response.body, subject = "The error").then { Outcome.Success(it.text("message")) }
    return StackError.Server(response.status, (message as? Outcome.Success)?.value)
}

/** The [subject] names the answer in the error, for example with the path of the request. */
internal inline fun <reified T> decode(
    text: String,
    subject: String,
): Outcome<T> =
    try {
        if (isNestedTooDeep(text)) throw SerializationException("It is nested too deep.")
        Outcome.Success(tolerantJson.decodeFromString<T>(text))
    } catch (exception: SerializationException) {
        val reason =
            exception.message
                .orEmpty()
                .lineSequence()
                .first()
        malformed("$subject is not the expected JSON: $reason")
    }

internal fun malformed(detail: String): Outcome.Failure = Outcome.Failure(StackError.Malformed(detail))

/** Stops at the first failure. */
internal inline fun <T, R> List<T>.thenAll(convert: (T) -> Outcome<R>): Outcome<List<R>> {
    val values = mutableListOf<R>()
    forEach { item ->
        when (val outcome = convert(item)) {
            is Outcome.Success -> values += outcome.value
            is Outcome.Failure -> return outcome
        }
    }
    return Outcome.Success(values)
}

internal fun pathSegment(text: String): String =
    URLEncoder.encode(text, Charsets.UTF_8).replace(oldValue = "+", newValue = "%20")
