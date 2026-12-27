package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CoroutineDispatcher
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse
import java.net.http.HttpResponse.BodyHandlers

/** Follows no redirect, because each request has a credential. It fails with an `IOException` without an answer. */
internal class GoogleClient(
    private val dispatcher: CoroutineDispatcher,
) {
    private val client = HttpClient.newBuilder().connectTimeout(HTTP_LIMIT).build()

    suspend fun post(
        address: URI,
        body: String,
        headers: Map<String, String>,
    ): HttpResponse<String> {
        val request = HttpRequest.newBuilder(address).POST(BodyPublishers.ofString(body))
        headers.forEach { (name, value) -> request.header(name, value) }
        return client.exchange(request.build(), BodyHandlers.ofString(), dispatcher)
    }
}
