package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.SocketEffect
import okhttp3.Headers.Companion.headersOf
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeTransportTrust
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.seconds

private const val PATH = "/api/tail"
private const val GRAFANA_PATH = "/grafana$PATH"
private const val LARGE_MESSAGES = 200
private const val LARGEST_MESSAGE = 8 * 1024 * 1024

class AuthenticatedStreamTest {
    @get:Rule
    internal val stack = SimulatedStack()
    private val app by lazy { TestApp(stack) }
    private val request =
        ApiRequest(
            method = ApiRequest.Method.GET,
            path = PATH,
            query = listOf("query" to "{job=\"a b\"}"),
            headers = mapOf("X-Loki-Response-Encoding-Flags" to "categorize-labels"),
        )

    @Test
    fun `gives the messages and then the reason of the server`() =
        runTest {
            app.signIn()
            acceptKnownTokens(
                onOpen = { socket ->
                    socket.send("a")
                    socket.send("b")
                    socket.close(code = 1011, reason = "reached tail max duration limit")
                },
            )

            val events = app.stream.open(stack.profile, request).toList()

            val end = StreamEnd.Closed(code = 1011, reason = "reached tail max duration limit")
            val messages = listOf("a", "b").map { StreamEvent.Message(it) }
            assertEquals(listOf(StreamEvent.Open) + messages + StreamEvent.Ended(end), events)
            val received = stack.requestsTo(GRAFANA_PATH).single()
            assertEquals("{job=\"a b\"}", received.url.queryParameter("query"))
            assertEquals("Bearer ${stack.accessTokens.single()}", received.headers["Authorization"])
            assertEquals("categorize-labels", received.headers["X-Loki-Response-Encoding-Flags"])
        }

    @Test
    fun `a refused token is renewed one time`() =
        runTest {
            app.signIn()
            stack.revokeAccess()
            acceptKnownTokens(onOpen = { it.close(code = 1000, reason = null) })

            assertEquals(StreamEnd.Closed(code = 1000, reason = ""), end())
            assertEquals(2, stack.requestsTo(GRAFANA_PATH).size)
        }

    @Test
    fun `a renewed token that Grafana also refuses is an error of the server`() =
        runTest {
            app.signIn()
            refuse(MockResponse(code = 401, body = """{"message":"Invalid JWT"}"""))

            assertEquals(StreamEnd.Failed(StackError.Server(401, "Invalid JWT")), end())
            assertEquals(2, stack.requestsTo(GRAFANA_PATH).size)
        }

    @Test
    fun `an answer in place of a connection has its meaning`() =
        runTest {
            app.signIn()
            val expected =
                listOf(
                    MockResponse(code = 400, body = "parse error") to
                        StreamEnd.Refused(ApiResponse(400, "parse error")),
                    MockResponse(code = 200, body = "<html>") to StreamEnd.Refused(ApiResponse(200, "<html>")),
                    MockResponse(code = 403, body = "<html>") to StreamEnd.Failed(StackError.Forbidden(null)),
                    MockResponse(code = 302, headers = headersOf("Location", "${stack.base}/login")) to
                        StreamEnd.Failed(StackError.RedirectedToLogin("localhost")),
                )

            expected.forEach { (response, end) ->
                refuse(response)
                assertEquals(end, end())
            }
            assertEquals("The token must not follow a redirect", emptyList<Any>(), stack.requestsTo("/login"))
        }

    @Test
    fun `an untrusted certificate is named`() =
        runTest {
            app.signIn()
            val trust = FakeTransportTrust(stack.otherTrustManager)
            val stranger = TestApp(stack, trust = trust, storage = app.storage)

            val events = stranger.stream.open(stack.profile, request).toList()

            assertEquals(listOf(StreamEvent.Ended(StreamEnd.Failed(StackError.UntrustedCertificate))), events)
        }

    @Test
    fun `a server that never answers is not reachable`() =
        runTest {
            val client = OkHttpClient.Builder().readTimeout(Duration.ofMillis(200)).build()
            app.signIn()
            refuse(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            val hasty = TestApp(stack = stack, trust = app.trust, storage = app.storage, client = client)

            assertEquals(StreamEnd.Failed(StackError.Unreachable), hasty.end())
        }

    @Test
    fun `a connection that became silent ends`() =
        runTest {
            app.signIn()
            val silence = CountDownLatch(1)
            acceptKnownTokens(onOpen = { silence.await(10, TimeUnit.SECONDS) })
            val pinging =
                TestApp(stack = stack, trust = app.trust, storage = app.storage, pingInterval = Duration.ofMillis(100))

            val events = pinging.stream.open(stack.profile, request).toList()
            silence.countDown()

            assertEquals(
                listOf(StreamEvent.Open, StreamEvent.Ended(StreamEnd.Failed(StackError.Unreachable))),
                events,
            )
        }

    @Test
    fun `a lost network explains the end`() =
        runTest {
            app.signIn()
            app.network.change(NetworkState.NONE)
            stack.stopGrafana()

            assertEquals(StreamEnd.Failed(StackError.NoNetwork(NetworkState.NONE)), end())
        }

    @Test
    fun `without a login there is no connection`() =
        runTest {
            assertEquals(StreamEnd.Failed(StackError.SignedOut), end())
            assertEquals(0, stack.requests.size)
        }

    @Test
    fun `a sign-out ends the stream and closes the connection`() {
        endsWhen { app.sessions.signOut(stack.profile.id) }
    }

    @Test
    fun `another user does not get the stream of the one before`() {
        endsWhen {
            stack.metadata = mapOf("userinfo_endpoint" to null)
            stack.identityClaims = mapOf("preferred_username" to JsonPrimitive("other"))
            app.signIn()
        }
    }

    @Test
    fun `a renewed token of the same user keeps the stream`() =
        onRealThreads {
            app.signIn()
            val server = CompletableDeferred<WebSocket>()
            acceptKnownTokens(onOpen = server::complete)
            val events = app.stream.open(stack.profile, request).produceIn(this)
            assertEquals(StreamEvent.Open, events.next())

            stack.revokeAccess()
            assertTrue(app.get() is Outcome.Success)
            server.await().send("still here")

            assertEquals(StreamEvent.Message("still here"), events.next())
            events.cancel()
        }

    @Test
    fun `the end of the collection closes the connection while it opens`() =
        onRealThreads {
            val sockets = WatchedSockets()
            val client = OkHttpClient.Builder().socketFactory(sockets).build()
            val watched = TestApp(stack = stack, trust = app.trust, storage = app.storage, client = client)
            app.signIn()
            val gate = Gate(GRAFANA_PATH)
            stack.override = gate::hold
            val events = watched.stream.open(stack.profile, request).produceIn(this)
            gate.awaitRequest()

            events.cancel()

            withTimeout(10.seconds) { sockets.closed.await() }
            gate.open()
        }

    /** A slow caller must slow the server. Otherwise the messages fill the memory of the phone. */
    @Test
    fun `messages wait at the server while nobody reads`() =
        onRealThreads {
            app.signIn()
            val sent = AtomicInteger()
            val text = "x".repeat(1_000_000)
            val stuck = CompletableDeferred<Unit>()
            acceptKnownTokens(
                onOpen = { socket ->
                    while (sent.get() < LARGE_MESSAGES && socket.send(text)) sent.incrementAndGet()
                    stuck.complete(Unit)
                },
            )
            val events = app.stream.open(stack.profile, request).produceIn(this)
            assertEquals(StreamEvent.Open, events.next())
            stuck.await()

            assertTrue("The client took all ${sent.get()} messages", sent.get() < LARGE_MESSAGES)
            repeat(sent.get()) { assertEquals(StreamEvent.Message(text), events.next()) }
            events.cancel()
        }

    @Test
    fun `a message above the limit ends the stream`() =
        runTest {
            app.signIn()
            acceptKnownTokens(onOpen = { socket -> socket.send("x".repeat(LARGEST_MESSAGE + 1)) })

            assertEquals(StreamEnd.Failed(StackError.AnswerTooLarge), end())
        }

    private fun endsWhen(act: suspend () -> Unit) {
        onRealThreads {
            app.signIn()
            val ended = CompletableDeferred<Unit>()
            acceptKnownTokens(onEnd = { ended.complete(Unit) })
            val events = app.stream.open(stack.profile, request).produceIn(this)
            assertEquals(StreamEvent.Open, events.next())

            act()

            assertEquals(StreamEvent.Ended(StreamEnd.Failed(StackError.SignedOut)), events.next())
            assertTrue(events.receiveCatching().isClosed)
            ended.await()
        }
    }

    private suspend fun TestApp.end(): StreamEnd =
        (stream.open(stack.profile, request).toList().last() as StreamEvent.Ended).reason

    private suspend fun end(): StreamEnd = app.end()

    private fun refuse(response: MockResponse) {
        stack.override = { sent -> response.takeIf { sent.url.encodedPath == GRAFANA_PATH } }
    }

    private fun acceptKnownTokens(
        onOpen: (WebSocket) -> Unit = {},
        onEnd: () -> Unit = {},
    ) {
        val listener =
            object : WebSocketListener() {
                override fun onOpen(
                    webSocket: WebSocket,
                    response: Response,
                ) = onOpen(webSocket)

                override fun onFailure(
                    webSocket: WebSocket,
                    t: Throwable,
                    response: Response?,
                ) = onEnd()
            }
        stack.override = { sent ->
            val token = sent.headers["Authorization"].orEmpty().removePrefix("Bearer ")
            val isForSocket = sent.url.encodedPath == GRAFANA_PATH && token in stack.accessTokens
            if (isForSocket) MockResponse.Builder().webSocketUpgrade(listener).build() else null
        }
    }

    private suspend fun ReceiveChannel<StreamEvent>.next(): StreamEvent = withTimeout(10.seconds) { receive() }

    // The virtual time of `runTest` does not wait for a socket.
    private fun onRealThreads(
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
        steps: suspend CoroutineScope.() -> Unit,
    ) = runTest { withContext(dispatcher) { coroutineScope(steps) } }
}
