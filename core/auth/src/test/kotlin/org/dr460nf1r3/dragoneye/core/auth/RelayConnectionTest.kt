package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Headers.Companion.headersOf
import org.dr460nf1r3.dragoneye.core.auth.SimulatedStack.Companion.RELAY_TOKEN
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The relay and Grafana never see the credential of each other. */
class RelayConnectionTest {
    @get:Rule
    internal val stack = SimulatedStack()
    private val app by lazy { TestApp(stack) }
    private val saved = Outcome.Success(Unit)

    @Test
    fun `sends only its own token and only to the relay`() =
        runTest {
            app.signIn()
            assertEquals(saved, app.relayTokens.save(stack.profile, " $RELAY_TOKEN\n"))
            val callsOfTheLogin = stack.requests.size

            assertEquals(Outcome.Success(ApiResponse(200, "{}")), ask())
            assertEquals(callsOfTheLogin, stack.requests.size)
            assertTrue(app.get() is Outcome.Success)

            val request = stack.relayRequests.single()
            assertEquals("/relay/api/v1/history/query", request.url.encodedPath)
            assertEquals(listOf("Bearer $RELAY_TOKEN"), request.headers.values("Authorization"))
            assertFalse(stack.accessTokens.any { it in "${request.headers}" })
            assertFalse(stack.requests.any { RELAY_TOKEN in "${it.headers}" })
        }

    /** The user can confuse the two addresses, and a wrong profile must not give the login to the relay. */
    @Test
    fun `no login of Grafana goes to the relay`() =
        runTest {
            val confused = stack.profile.copy(grafanaUrl = stack.relayUrl.removeSuffix("/relay"))
            val refused = StackError.Malformed("The relay and Grafana have the same address")
            app.signIn(confused)
            app.relayTokens.save(confused, RELAY_TOKEN)

            assertEquals(Outcome.Failure(refused), app.get(profile = confused))
            assertEquals(Outcome.Failure(refused), ask(confused))
            val password = confused.copy(login = LoginMethod.Password)
            assertEquals(
                LoginResult.Failed(refused),
                app.sessions.signIn(password, userName = "dragon", password = "password"),
            )
            val account = confused.copy(login = LoginMethod.ServiceAccount)
            assertEquals(LoginResult.Failed(refused), app.sessions.signInWithToken(account, "token"))

            assertEquals(emptyList<Any>(), stack.relayRequests)
        }

    @Test
    fun `another relay does not get the token`() =
        runTest {
            app.relayTokens.save(stack.profile, RELAY_TOKEN)
            val moved = stack.profile.copy(relayUrl = stack.relayUrl + "2")

            assertTrue(ask(moved).isForbidden())
            assertEquals(listOf(true, false), listOf(stack.profile, moved).map { app.relayTokens.isSaved(it).first() })
            assertEquals(emptyList<Any>(), stack.relayRequests)
        }

    @Test
    fun `sends nothing without a relay or without a token`() =
        runTest {
            assertEquals(Outcome.Failure(StackError.NotFound), ask(stack.profile.copy(relayUrl = null)))
            assertTrue(ask().isForbidden())
            assertEquals(emptyList<Any>(), stack.relayRequests)
        }

    @Test
    fun `a refused token does not end the session of Grafana`() =
        runTest {
            app.signIn()
            app.relayTokens.save(stack.profile, "old-token")

            assertEquals(Outcome.Failure(StackError.Forbidden("Not the token of the relay")), ask())
            assertTrue(app.state() is SessionState.SignedIn)
            assertEquals(1, stack.relayRequests.size)
        }

    @Test
    fun `does not follow a redirect`() =
        runTest {
            app.relayTokens.save(stack.profile, RELAY_TOKEN)
            stack.relayOverride = MockResponse(code = 307, headers = headersOf("Location", "${stack.base}/other"))

            assertEquals(Outcome.Failure(StackError.RedirectedToLogin("localhost")), ask())
            assertEquals(emptyList<Any>(), stack.requests)
        }

    @Test
    fun `never sends the token without encryption`() =
        runTest {
            val plain = MockWebServer()
            plain.use { server ->
                server.start()
                val unencrypted = stack.profile.copy(relayUrl = "http://localhost:${server.port}")
                app.relayTokens.save(unencrypted, RELAY_TOKEN)

                assertEquals(Outcome.Failure(StackError.Unreachable), ask(unencrypted))
            }
            assertEquals(0, plain.requestCount)
        }

    @Test
    fun `gives a typed error for a wrong address and for a text that is not a token`() =
        runTest {
            val invalid = stack.profile.copy(relayUrl = "relay")
            app.relayTokens.save(invalid, RELAY_TOKEN)

            assertTrue((ask(invalid) as Outcome.Failure).error is StackError.Malformed)
            listOf("", "two words", "tökén").forEach { pasted ->
                val result = app.relayTokens.save(stack.profile, pasted) as Outcome.Failure
                assertTrue(result.error is StackError.Malformed)
                assertFalse(pasted.isNotEmpty() && pasted in "$result")
            }
            assertFalse(app.relayTokens.isSaved(stack.profile).first())
        }

    @Test
    fun `keeps the token until the user deletes it or signs out`() =
        runTest {
            app.relayTokens.save(stack.profile, RELAY_TOKEN)
            app.signIn()
            assertTrue("A login of Grafana must keep it", app.restarted().hasRelayToken())

            app.relayTokens.delete(stack.profile.id)
            assertFalse(app.hasRelayToken())
            assertTrue(app.state() is SessionState.SignedIn)

            app.relayTokens.save(stack.profile, RELAY_TOKEN)
            app.sessions.signOut(stack.profile.id)
            assertFalse(RELAY_TOKEN in app.savedText())
        }

    @Test
    fun `gives a typed error when the token cannot be saved`() =
        runTest {
            val broken = TestApp(stack, storage = BrokenStorage)

            val failed = Outcome.Failure(StackError.StorageFailed)
            assertEquals(failed, broken.relayTokens.save(stack.profile, RELAY_TOKEN))
            assertFalse(broken.hasRelayToken())
        }

    private suspend fun ask(profile: Profile = stack.profile) =
        app.relayHttp.send(profile, ApiRequest(ApiRequest.Method.POST, "/api/v1/history/query"))

    private suspend fun TestApp.hasRelayToken() = relayTokens.isSaved(stack.profile).first()

    private fun Outcome<*>.isForbidden() = (this as? Outcome.Failure)?.error is StackError.Forbidden
}
