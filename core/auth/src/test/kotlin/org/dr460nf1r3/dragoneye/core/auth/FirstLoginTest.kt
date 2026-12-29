package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Grafana refuses all requests of a user while it creates the user for the first one. */
class FirstLoginTest {
    @get:Rule
    internal val stack = SimulatedStack()
    private val app by lazy { TestApp(stack) }

    @Test
    fun `Grafana knows the user before the session starts`() =
        runTest {
            stack.tokenFields = mapOf("refresh_token" to null)
            var isUserKnown = false
            stack.override = { request ->
                if (request.url.encodedPath.startsWith("/grafana")) {
                    val isInSession = runBlocking { app.state() } is SessionState.SignedIn
                    isUserKnown = isUserKnown || !isInSession
                    MockResponse(code = 401).takeUnless { isUserKnown }
                } else {
                    null
                }
            }

            app.signIn()

            assertTrue(app.get("/api/search") is Outcome.Success)
            assertTrue(app.state() is SessionState.SignedIn)
        }

    /** The code of the provider works only once, so another attempt would need the browser again. */
    @Test
    fun `an error of Grafana does not stop the login`() =
        runTest {
            listOf(401, 500).forEach { status ->
                stack.override = { request ->
                    MockResponse(code = status).takeIf { request.url.encodedPath.startsWith("/grafana") }
                }

                assertEquals(LoginResult.SignedIn, app.sessions.completeLogin(app.callback()))
            }
        }
}
