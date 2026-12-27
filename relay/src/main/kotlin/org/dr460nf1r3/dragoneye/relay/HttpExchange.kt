package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.future.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.net.http.HttpResponse.BodyHandler
import java.net.http.HttpResponse.BodyHandlers
import java.net.http.HttpTimeoutException
import java.time.Duration

/** For the connection, and for the whole answer. */
internal val HTTP_LIMIT: Duration = Duration.ofSeconds(10)

/**
 * Fails with an `IOException` if the answer is not complete within the [limit]. `HttpRequest.timeout` ends with the
 * headers, so it does not limit a server that stalls the body. No thread waits for the answer.
 */
internal suspend fun <T> HttpClient.exchange(
    request: HttpRequest,
    body: BodyHandler<T>,
    dispatcher: CoroutineDispatcher,
    limit: Duration = HTTP_LIMIT,
): HttpResponse<T> =
    withContext(dispatcher) { withTimeoutOrNull(limit.toMillis()) { sendAsync(request, body).await() } }
        ?: throw HttpTimeoutException("The answer is not complete after $limit")

/** Ends the exchange after the headers, so the other server cannot hold it with a body that has no end. */
internal suspend fun HttpClient.exchangeHeaders(
    request: HttpRequest,
    dispatcher: CoroutineDispatcher,
): HttpResponse<*> = exchange(request, BodyHandlers.ofInputStream(), dispatcher).also { it.body().close() }
