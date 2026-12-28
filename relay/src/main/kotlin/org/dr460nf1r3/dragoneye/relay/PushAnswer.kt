package org.dr460nf1r3.dragoneye.relay

import java.net.HttpURLConnection
import java.net.http.HttpResponse
import java.time.Duration
import kotlin.jvm.optionals.getOrNull

private const val TOO_MANY_REQUESTS = 429
private val SUCCESS = 200..299
private val SERVER_ERROR = 500..599

/**
 * The meaning for a service that uses the statuses of HTTP as Web Push and FCM do. `Retry-After` can also be a date,
 * but the push services send seconds.
 */
internal fun HttpResponse<*>.toPushResult(): PushResult =
    when (val status = statusCode()) {
        in SUCCESS -> PushResult.Delivered
        HttpURLConnection.HTTP_NOT_FOUND, HttpURLConnection.HTTP_GONE -> PushResult.Gone
        TOO_MANY_REQUESTS, in SERVER_ERROR -> PushResult.Later(retryAfter())
        else -> PushResult.Refused(status)
    }

private fun HttpResponse<*>.retryAfter(): Duration? =
    headers()
        .firstValue("Retry-After")
        .getOrNull()
        ?.toLongOrNull()
        ?.takeIf { it > 0 }
        ?.let(Duration::ofSeconds)
