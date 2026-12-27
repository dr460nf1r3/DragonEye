package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import mockwebserver3.MockResponse
import mockwebserver3.SocketEffect
import okhttp3.Headers
import okhttp3.Headers.Companion.headersOf

/**
 * Sends the status, the headers and one byte of the body, and then nothing more. `throttleBody` is not the same,
 * because it also slows the body of the request down, and the headers then never come.
 */
internal fun stalledAnswer(
    code: Int = 200,
    headers: Headers = headersOf(),
): MockResponse =
    MockResponse
        .Builder()
        .code(code)
        .headers(headers)
        .body("[]")
        .onResponseBody(SocketEffect.Stall)
        .build()

/** The time of a test only passes while nothing else happens, so the limit for a stalled server ends at once. */
internal fun TestScope.dispatcherFor(
    isStalled: Boolean,
    usual: CoroutineDispatcher = Dispatchers.IO,
): CoroutineDispatcher = if (isStalled) StandardTestDispatcher(testScheduler) else usual
