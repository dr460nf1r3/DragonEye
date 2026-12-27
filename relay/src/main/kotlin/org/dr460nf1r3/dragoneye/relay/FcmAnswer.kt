package org.dr460nf1r3.dragoneye.relay

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.http.HttpResponse
import java.time.Duration

private const val FCM_ERROR = "type.googleapis.com/google.firebase.fcm.v1.FcmError"
private const val TOO_MANY_REQUESTS = 429
private val QUOTA_PAUSE = Duration.ofMinutes(1)
private val JSON = Json { ignoreUnknownKeys = true }

/**
 * FCM also answers 404 for a wrong project, so only its own error code ends the registration of a device. It wants a
 * pause of a minute after a 429 without `Retry-After`.
 */
internal fun HttpResponse<String>.toFcmResult(): PushResult {
    val result = toPushResult()
    return when {
        result == PushResult.Gone && !isUnregistered(body()) -> PushResult.Refused(statusCode())
        result == PushResult.Later(after = null) && statusCode() == TOO_MANY_REQUESTS -> PushResult.Later(QUOTA_PAUSE)
        else -> result
    }
}

private fun isUnregistered(body: String): Boolean =
    try {
        val details = JSON.decodeFromString<ErrorBody>(body).error.details
        ErrorBody.Detail(type = FCM_ERROR, code = "UNREGISTERED") in details
    } catch (_: IllegalArgumentException) {
        false
    }

@Serializable
private data class ErrorBody(
    val error: Status,
) {
    @Serializable
    data class Status(
        val details: List<Detail> = emptyList(),
    )

    @Serializable
    data class Detail(
        @SerialName("@type") val type: String? = null,
        @SerialName("errorCode") val code: String? = null,
    )
}
