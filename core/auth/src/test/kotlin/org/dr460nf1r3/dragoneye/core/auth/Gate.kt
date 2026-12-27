package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.CompletableDeferred
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Holds the answer for [path] until the test opens the gate, so the test acts while a request is on its way. */
internal class Gate(
    private val path: String,
) {
    private val arrived = CompletableDeferred<Unit>()
    private val opened = CountDownLatch(1)

    /** Null, so the stack gives its normal answer afterwards. */
    fun hold(request: RecordedRequest): MockResponse? {
        if (request.url.encodedPath == path) {
            arrived.complete(Unit)
            opened.await(LIMIT_SECONDS, TimeUnit.SECONDS)
        }
        return null
    }

    suspend fun awaitRequest() {
        arrived.await()
    }

    fun open() {
        opened.countDown()
    }

    private companion object {
        const val LIMIT_SECONDS = 10L
    }
}
