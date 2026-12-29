package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import mockwebserver3.MockResponse
import org.dr460nf1r3.dragoneye.core.auth.SimulatedStack.Companion.TOKEN_PATH
import org.dr460nf1r3.dragoneye.core.auth.SimulatedStack.Companion.formOf
import org.dr460nf1r3.dragoneye.core.auth.SimulatedStack.Companion.json
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

class LoginTest {
    @get:Rule
    internal val stack = SimulatedStack()
    private val app by lazy { TestApp(stack) }

    @Test
    fun `signs in with the identity of the server`() =
        runTest {
            app.signIn()

            val user = UserIdentity(login = "dragon", displayName = "Dragon Admin", email = "dragon@example.org")
            assertEquals(SessionState.SignedIn(user), app.state())
        }

    @Test
    fun `asks for a refresh token and for the scheme of the app`() =
        runTest {
            val login = app.sessions.beginLogin(stack.profile) as Outcome.Success

            assertTrue(login.value.authorizationUrl, "offline_access" in login.value.authorizationUrl)
            assertEquals("org.dr460nf1r3.dragoneye", login.value.redirectScheme)
        }

    @Test
    fun `accepts an issuer with a slash at the end`() =
        runTest {
            val url = app.authorizationUrl(profileAt("${stack.base}/"))

            assertEquals(LoginResult.SignedIn, app.sessions.completeLogin(stack.approve(url)))
        }

    @Test
    fun `completes the login in a new process`() =
        runTest {
            val callback = app.callback()

            val restarted = app.restarted()

            assertEquals(LoginResult.SignedIn, restarted.sessions.completeLogin(callback))
            assertTrue(restarted.state() is SessionState.SignedIn)
        }

    @Test
    fun `gives the same result when both browser paths deliver the redirect`() =
        runTest {
            val callback = app.callback()

            val results = List(2) { async { app.sessions.completeLogin(callback) } }.awaitAll()
            val later = app.restarted().sessions.completeLogin(callback)

            assertEquals(List(3) { LoginResult.SignedIn }, results + later)
            assertEquals(1, stack.requestsTo(TOKEN_PATH).size)
        }

    @Test
    fun `gives the same failure for the same redirect`() =
        runTest {
            val callback = app.callback()
            stack.override = { request -> json("no").takeIf { request.url.encodedPath == TOKEN_PATH } }
            val failure = app.sessions.completeLogin(callback)
            stack.override = { null }

            assertTrue("$failure", failure is LoginResult.Failed)
            assertEquals(failure, app.sessions.completeLogin(callback))
        }

    @Test
    fun `a redirect with another state neither signs in nor ends the login`() =
        runTest {
            val callback = app.callback()
            val forged =
                listOf(
                    callback.replace(oldValue = "state=", newValue = "state=x"),
                    callback.substringBefore("&state="),
                    "org.dr460nf1r3.dragoneye:/oauth2redirect?error=access_denied",
                    "org.dr460nf1r3.dragoneye:/other?${callback.substringAfter('?')}",
                    "org.dr460nf1r3.dragoneye://oauth2redirect?${callback.substringAfter('?')}",
                    "",
                )

            forged.forEach { redirect ->
                assertFalse(redirect, app.sessions.isExpected(redirect))
                assertEquals(redirect, LoginResult.StateMismatch, app.sessions.completeLogin(redirect))
            }

            assertTrue(app.sessions.isExpected(callback))
            assertEquals(LoginResult.SignedIn, app.sessions.completeLogin(callback))
        }

    @Test
    fun `expects the redirect of the last login only until the next one starts`() =
        runTest {
            val first = app.callback()
            app.sessions.completeLogin(first)
            assertTrue("the second browser path", app.sessions.isExpected(first))

            val second = app.callback()
            assertEquals(listOf(false, true), listOf(first, second).map { app.sessions.isExpected(it) })
        }

    @Test
    fun `refuses a redirect from another server`() =
        runTest {
            val callback = app.callback()

            val foreign = callback.replace(oldValue = "iss=https", newValue = "iss=https%3A%2F%2Fevil")
            val silent = callback.replace(Regex("iss=[^&]*&"), "")

            assertEquals(LoginResult.StateMismatch, app.sessions.completeLogin(foreign))
            assertEquals(LoginResult.StateMismatch, app.sessions.completeLogin(silent))
            assertEquals(emptyList<Any>(), stack.requestsTo(TOKEN_PATH))
        }

    @Test
    fun `a new login replaces the one before`() =
        runTest {
            val abandoned = app.callback()
            val current = app.callback()

            assertEquals(LoginResult.StateMismatch, app.sessions.completeLogin(abandoned))
            assertEquals(LoginResult.SignedIn, app.sessions.completeLogin(current))
        }

    @Test
    fun `refuses an identity that is not for this login`() =
        runTest {
            val claims = mapOf("nonce" to "other", "aud" to "other", "iss" to "https://evil.example", "sub" to "other")
            claims.forEach { (name, value) ->
                stack.identityClaims = mapOf(name to JsonPrimitive(value))

                val result = app.sessions.completeLogin(app.callback())

                assertTrue("$name: $result", (result as? LoginResult.Failed)?.error is StackError.Malformed)
                assertEquals(name, SessionState.SignedOut, app.state())
            }
        }

    @Test
    fun `reports the refusal of the server each time`() =
        runTest {
            val state = app.callback().substringAfter("&iss=")
            val refusal = "org.dr460nf1r3.dragoneye:/oauth2redirect?error=access_denied&iss=$state"

            assertEquals(LoginResult.Denied("access_denied"), app.sessions.completeLogin(refusal))
            assertEquals(LoginResult.Denied("access_denied"), app.restarted().sessions.completeLogin(refusal))
            assertEquals(SessionState.SignedOut, app.state())
        }

    @Test
    fun `keeps the session when the caller goes away during the exchange`() =
        runTest {
            val callback = app.callback()
            val gate = Gate(TOKEN_PATH).also { stack.override = it::hold }

            val login = async { app.sessions.completeLogin(callback) }
            gate.awaitRequest()
            login.cancel()
            gate.open()
            login.join()

            assertTrue(app.state() is SessionState.SignedIn)
        }

    @Test
    fun `gives a typed error for a wrong issuer`() =
        runTest {
            val errors =
                listOf("", "no url", stack.base.replace(oldValue = "https", newValue = "http"), "${stack.base}/other")
                    .associateWith { app.sessions.beginLogin(profileAt(it)) }

            errors.forEach { (issuer, outcome) -> assertTrue("$issuer: $outcome", outcome is Outcome.Failure) }
        }

    @Test
    fun `refuses the configuration of another issuer or without encryption`() =
        runTest {
            val valid =
                """{"issuer":"${stack.base}","authorization_endpoint":"${stack.base}/a",""" +
                    """"token_endpoint":"${stack.base}/t","userinfo_endpoint":"${stack.base}/u"}"""
            val invalid =
                listOf(
                    "<html>",
                    valid.replace(oldValue = """"issuer":"https""", newValue = """"issuer":"https://evil"""),
                    valid.replace(oldValue = "${stack.base}/a", newValue = "http://localhost/a"),
                )

            stack.override = { json(valid) }
            assertTrue(app.sessions.beginLogin(stack.profile) is Outcome.Success)
            invalid.forEach { text ->
                stack.override = { json(text) }
                val outcome = app.sessions.beginLogin(stack.profile)
                assertTrue("$text: $outcome", (outcome as? Outcome.Failure)?.error is StackError.Malformed)
            }
        }

    @Test
    fun `sign-out ends the session here and on the server`() =
        runTest {
            app.signIn()

            app.sessions.signOut(stack.profile.id)

            assertEquals(SessionState.SignedOut, app.state())
            val revoked = formOf(stack.requestsTo(SimulatedStack.REVOCATION_PATH).single())
            assertTrue("$revoked", revoked.getValue("token").startsWith("refresh-secret"))
            assertEquals(Outcome.Failure(StackError.SignedOut), app.get())
        }

    /** The process can end while the server does not answer, and the data must be gone by then. */
    @Test
    fun `the data of the user goes after the login and before a request to the server`() =
        runTest {
            app.signIn()
            val steps = mutableListOf<Any>()
            val sessions =
                app.sessionsWith { _, removal ->
                    removal().also {
                        steps += app.state()
                        steps += stack.requestsTo(SimulatedStack.REVOCATION_PATH).size
                    }
                }

            sessions.signOut(stack.profile.id)

            assertEquals(listOf(SessionState.SignedOut, 0), steps)
            assertEquals(1, stack.requestsTo(SimulatedStack.REVOCATION_PATH).size)
        }

    @Test
    fun `sign-out works when the server does not answer`() =
        runTest {
            app.signIn()
            stack.override = { MockResponse(code = 502) }

            app.sessions.signOut(stack.profile.id)

            assertEquals(SessionState.SignedOut, app.state())
        }

    @Test
    fun `sign-out ends a login that waits for the browser`() =
        runTest {
            val callback = app.callback()

            app.sessions.signOut(stack.profile.id)

            assertEquals(LoginResult.StateMismatch, app.sessions.completeLogin(callback))
        }

    @Test
    fun `each profile has its own session`() =
        runTest {
            app.signIn()
            val work = stack.profile.copy(id = ProfileId("work"))
            app.sessions.completeLogin(stack.approve(app.authorizationUrl(work)))

            app.sessions.signOut(work.id)

            assertTrue(app.state() is SessionState.SignedIn)
            assertNotEquals(Outcome.Failure(StackError.SignedOut), app.get())
        }

    @Test
    fun `no secret is in the log`() =
        runTest {
            app.signIn()
            app.clock.advance(3600.seconds)
            app.get()
            stack.revokeAll()
            app.get()

            val lines = app.logger.lines
            assertTrue("The refused session is not in the log", lines.isNotEmpty())
            assertEquals(emptyList<String>(), lines.filter { "secret" in it || "code-" in it })
        }

    private fun profileAt(issuer: String) = stack.profile.copy(login = LoginMethod.Oidc(issuer, "dragoneye"))
}
