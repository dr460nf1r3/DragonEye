package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import okhttp3.Protocol
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private const val LIMIT = 16 * 1024 * 1024

class LargeAnswerTest {
    @get:Rule
    internal val stack = SimulatedStack(Protocol.HTTP_1_1)
    private val app by lazy { TestApp(stack) }

    @Test
    fun `an answer up to the limit arrives`() =
        runTest {
            app.signIn()
            stack.grafanaOverride = MockResponse(body = "x".repeat(LIMIT))

            assertEquals(LIMIT, (app.get() as Outcome.Success).value.body.length)
        }

    /** The rest of the answer never comes, so this ends only if the app does not wait for it. */
    @Test
    fun `an answer that says its size is refused before it arrives`() =
        runTest {
            app.signIn()
            stack.grafanaOverride =
                MockResponse
                    .Builder()
                    .body("x")
                    .setHeader(name = "Content-Length", value = LIMIT + 1)
                    .build()

            assertEquals(Outcome.Failure(StackError.AnswerTooLarge), app.get())
        }

    /** An answer with gzip has no size either. */
    @Test
    fun `an answer without its size is refused at the limit`() =
        runTest {
            app.signIn()
            stack.grafanaOverride = MockResponse.Builder().chunkedBody("x".repeat(LIMIT + 1), LIMIT / 4).build()

            assertEquals(Outcome.Failure(StackError.AnswerTooLarge), app.get())
        }

    @Test
    fun `nobody knows the result of a write with such an answer`() =
        runTest {
            app.signIn()
            stack.grafanaOverride = MockResponse(body = "x".repeat(LIMIT + 1))

            val write = ApiRequest(ApiRequest.Method.DELETE, "/api/user/stars/dashboard/uid/node")
            assertEquals(Outcome.Failure(StackError.AnswerLost), app.http.send(stack.profile, write))
        }
}
