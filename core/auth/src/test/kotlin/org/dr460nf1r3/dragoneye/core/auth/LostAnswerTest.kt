package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import okhttp3.Headers.Companion.headersOf
import okhttp3.Protocol
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.SimulatedStack.Companion.LOST_ANSWER
import org.dr460nf1r3.dragoneye.core.auth.SimulatedStack.Companion.RELAY_TOKEN
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

private val JSON = RequestContent.Json("{}")
private const val ALERTMANAGER = "/api/datasources/proxy/uid/alertmanager/api/v2"
private const val STAR = "/api/user/stars/dashboard/uid/node"
private const val DEVICE = "/api/v1/devices/8d8ac610-566d-4ef0-9c22-186b2a5ed793"

/** The connection ends after the server has the request. OkHttp has an earlier connection, so it can try again. */
@RunWith(Parameterized::class)
class LostAnswerTest(
    protocol: Protocol,
) {
    @get:Rule
    internal val stack = SimulatedStack(protocol)
    private val app by lazy { TestApp(stack) }

    private val writesToGrafana =
        listOf(
            ApiRequest(Method.POST, "$ALERTMANAGER/silences", body = JSON),
            ApiRequest(Method.DELETE, "$ALERTMANAGER/silence/1"),
            ApiRequest(Method.POST, STAR),
            ApiRequest(Method.DELETE, STAR),
        )
    private val writesToRelay =
        listOf(ApiRequest(Method.PUT, DEVICE, body = JSON), ApiRequest(Method.DELETE, DEVICE))

    @Test
    fun `sends each write one time if the answer is lost`() = isSentOnce(LOST_ANSWER)

    @Test
    fun `sends each write one time if the server asks for another attempt`() =
        isSentOnce(MockResponse(code = 503, headers = headersOf("Retry-After", "0")))

    @Test
    fun `sends each write one time if the server waited too long for it`() = isSentOnce(MockResponse(code = 408))

    @Test
    fun `nobody knows the result of a write without an answer`() = isUnknown(LOST_ANSWER)

    /** A proxy gives these states also if the connection to the service ended after the write. */
    @Test
    fun `nobody knows the result of a write that a proxy lost`() =
        listOf(502, 504).forEach { isUnknown(MockResponse(code = it)) }

    /** The permission is missing, but a VPN reached the server. */
    @Test
    fun `a missing permission is not the reason after the server had the write`() {
        app.localNetwork.blockedHosts += "localhost"
        isUnknown(LOST_ANSWER)
    }

    @Test
    fun `a write that did not leave the phone changed nothing`() =
        runTest {
            val gone = stack.profile.copy(grafanaUrl = "https://localhost:1")
            app.signIn(gone)

            writesToGrafana.forEach { write ->
                assertEquals(Outcome.Failure(StackError.Unreachable), app.http.send(gone, write))
            }
        }

    @Test
    fun `a read without an answer is unreachable`() =
        runTest {
            connect()
            val query = ApiRequest(method = Method.POST, path = "/api/ds/query", body = JSON, isRead = true)

            listOf(ApiRequest(Method.GET, "/api/user/stars"), query).forEach { read ->
                assertEquals(Outcome.Failure(StackError.Unreachable), toGrafana(read, LOST_ANSWER))
                assertEquals(Outcome.Failure(StackError.Server(502, null)), toGrafana(read, MockResponse(code = 502)))
            }
        }

    private fun isUnknown(answer: MockResponse) =
        runTest {
            connect()
            val unknown = Outcome.Failure(StackError.AnswerLost)
            writesToGrafana.forEach { assertEquals("$it", unknown, toGrafana(it, answer)) }
            writesToRelay.forEach { assertEquals("$it", unknown, toRelay(it, answer)) }
        }

    private fun isSentOnce(answer: MockResponse) =
        runTest {
            connect()
            writesToGrafana.forEach { toGrafana(it, answer) }
            writesToRelay.forEach { toRelay(it, answer) }

            val received = (stack.requests + stack.relayRequests).groupingBy { "${it.method} ${it.target}" }.eachCount()
            val writes = writesToGrafana.map { "/grafana" to it } + writesToRelay.map { "/relay" to it }
            val names = writes.map { (server, write) -> "${write.method} $server${write.path}" }
            assertEquals(names.associateWith { 1 }, names.associateWith { received[it] })
        }

    private suspend fun connect() {
        stack.grafanaOverride = null
        app.signIn()
        app.relayTokens.save(stack.profile, RELAY_TOKEN)
    }

    private suspend fun toGrafana(
        request: ApiRequest,
        answer: MockResponse,
    ): Outcome<ApiResponse> {
        stack.grafanaOverride = null
        assertTrue(app.get() is Outcome.Success)
        stack.grafanaOverride = answer
        return app.http.send(stack.profile, request)
    }

    private suspend fun toRelay(
        request: ApiRequest,
        answer: MockResponse,
    ): Outcome<ApiResponse> {
        stack.relayOverride = null
        assertTrue(app.relayHttp.send(stack.profile, ApiRequest(Method.GET, "/")) is Outcome.Success)
        stack.relayOverride = answer
        return app.relayHttp.send(stack.profile, request)
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun protocols() = listOf(Protocol.HTTP_1_1, Protocol.HTTP_2)
    }
}
