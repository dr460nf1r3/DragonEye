package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import mockwebserver3.SocketEffect
import org.dr460nf1r3.dragoneye.core.auth.SimulatedStack.Companion.TOKEN_PATH
import org.dr460nf1r3.dragoneye.core.auth.SimulatedStack.Companion.formOf
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class RefreshTest {
    @get:Rule
    internal val stack = SimulatedStack()
    private val app by lazy { TestApp(stack) }

    @Test
    fun `uses the token until shortly before it expires`() =
        runTest {
            app.signIn()

            app.clock.advance(58.minutes)
            app.get()
            assertEquals(0, refreshes())

            app.clock.advance(90.seconds)
            assertTrue(app.get() is Outcome.Success)
            assertEquals(1, refreshes())
            assertEquals("Bearer ${stack.accessTokens.last()}", stack.requests.last().headers["Authorization"])
        }

    @Test
    fun `a token with a short life serves more than one call`() =
        runTest {
            stack.tokenLifetime = 30
            app.signIn()

            repeat(3) { app.get() }

            assertEquals(0, refreshes())
        }

    @Test
    fun `without a lifetime the token serves until Grafana refuses it`() =
        runTest {
            stack.tokenLifetime = null
            app.signIn()
            app.clock.advance(30.days)

            app.get()
            assertEquals(0, refreshes())

            stack.revokeAccess()
            assertTrue(app.get() is Outcome.Success)
        }

    @Test
    fun `parallel calls share one refresh`() =
        runTest {
            app.signIn()
            app.clock.advance(60.minutes)

            assertParallelCallsRefreshOnce()
        }

    @Test
    fun `parallel calls that Grafana refuses share one refresh`() =
        runTest {
            app.signIn()
            stack.revokeAccess()

            assertParallelCallsRefreshOnce()
        }

    @Test
    fun `stops after one retry when Grafana refuses each token`() =
        runTest {
            app.signIn()
            val before = stack.requests.count { it.isForGrafana() }
            stack.override = { request ->
                MockResponse(code = 401, body = """{"message":"Invalid JWT"}""").takeIf { request.isForGrafana() }
            }

            assertEquals(Outcome.Failure(StackError.Server(401, "Invalid JWT")), app.get())
            assertEquals(1, refreshes())
            assertEquals(before + 2, stack.requests.count { it.isForGrafana() })
        }

    @Test
    fun `saves the new tokens before it uses them`() {
        val unsaved = CopyOnWriteArrayList<String>()
        runBlocking { app.signIn() }
        stack.override = { request ->
            val token = request.headers["Authorization"].orEmpty().removePrefix("Bearer ")
            if (request.isForGrafana() && token !in runBlocking { app.savedText() }) unsaved += token
            null
        }

        app.clock.advance(60.minutes)
        runBlocking { app.get() }

        assertEquals(1, refreshes())
        assertEquals(emptyList<String>(), unsaved)
    }

    @Test
    fun `keeps the rotated token when the caller goes away`() =
        runTest {
            val gate = holdRefresh()

            val call = launch { app.get() }
            gate.awaitRequest()
            call.cancel()
            gate.open()
            call.join()

            assertTrue(app.get() is Outcome.Success)
            assertEquals(1, refreshes())
        }

    @Test
    fun `signs out when the server refuses the refresh token`() =
        runTest {
            app.signIn()
            stack.revokeAll()

            assertEquals(Outcome.Failure(StackError.SignedOut), app.get())
            assertEquals(SessionState.SignedOut, app.state())
        }

    @Test
    fun `keeps the session when the server has a fault`() =
        runTest {
            app.signIn()
            app.clock.advance(60.minutes)
            stack.override = { MockResponse(code = 503) }
            assertEquals(Outcome.Failure(StackError.Server(503, null)), app.get())

            stack.override = { null }

            assertTrue(app.get() is Outcome.Success)
        }

    @Test
    fun `does not send the same refresh token two times when the connection breaks`() =
        runTest {
            app.signIn()
            app.clock.advance(60.minutes)
            val broken = MockResponse.Builder().onResponseStart(SocketEffect.CloseSocket()).build()
            stack.override = { request -> broken.takeIf { request.url.encodedPath == TOKEN_PATH } }

            assertEquals(Outcome.Failure(StackError.Unreachable), app.get())

            assertEquals(1, refreshes())
        }

    @Test
    fun `keeps the refresh token when the server does not rotate it`() =
        runTest {
            app.signIn()
            val answer = MockResponse(body = """{"access_token":"next","expires_in":3600}""")
            stack.override = { request -> answer.takeIf { request.url.encodedPath == TOKEN_PATH } }

            repeat(2) {
                app.clock.advance(60.minutes)
                app.get()
            }

            val sent = stack.requestsTo(TOKEN_PATH).takeLast(2).map { formOf(it).getValue("refresh_token") }
            assertEquals(1, sent.toSet().size)
        }

    @Test
    fun `sign-out during a refresh does not bring the session back`() =
        runTest {
            val gate = holdRefresh()
            val granted = MockResponse(body = """{"access_token":"late","refresh_token":"late","expires_in":3600}""")
            stack.override =
                { request -> gate.hold(request) ?: granted.takeIf { request.url.encodedPath == TOKEN_PATH } }

            val call = async { app.get() }
            gate.awaitRequest()
            app.sessions.signOut(stack.profile.id)
            gate.open()

            assertEquals(Outcome.Failure(StackError.SignedOut), call.await())
            assertEquals(SessionState.SignedOut, app.state())
        }

    @Test
    fun `does not give the session to another issuer or client`() =
        runTest {
            app.signIn()
            app.clock.advance(60.minutes)
            val before = stack.requests.size

            val answer = app.get(profile = stack.profile.copy(login = LoginMethod.Oidc(stack.base, clientId = "other")))

            assertEquals(Outcome.Failure(StackError.SignedOut), answer)
            assertEquals(before, stack.requests.size)
            assertEquals(SessionState.SignedOut, app.state())
        }

    @Test
    fun `sends nothing without a session`() =
        runTest {
            assertEquals(Outcome.Failure(StackError.SignedOut), app.get())
            assertEquals(0, stack.requests.size)
        }

    private suspend fun assertParallelCallsRefreshOnce() {
        val answers = coroutineScope { List(20) { async { app.get() } }.awaitAll() }

        assertTrue("$answers", answers.all { it is Outcome.Success })
        assertEquals(1, refreshes())
    }

    private suspend fun holdRefresh(): Gate {
        app.signIn()
        app.clock.advance(60.minutes)
        return Gate(TOKEN_PATH).also { stack.override = it::hold }
    }

    private fun refreshes(): Int = stack.requestsTo(TOKEN_PATH).count { formOf(it)["grant_type"] == "refresh_token" }

    private fun RecordedRequest.isForGrafana() = url.encodedPath.startsWith("/grafana/")
}
