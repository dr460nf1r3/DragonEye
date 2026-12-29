package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import mockwebserver3.MockResponse
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.dr460nf1r3.dragoneye.core.auth.SimulatedStack.Companion.TOKEN_PATH
import org.dr460nf1r3.dragoneye.core.auth.SimulatedStack.Companion.formOf
import org.dr460nf1r3.dragoneye.core.auth.SimulatedStack.Companion.json
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.RedirectUri
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/** What the standards leave to the provider, and what the provider of the test stack does not show. */
class ProviderTest {
    @get:Rule
    internal val stack = SimulatedStack()
    private val app by lazy { TestApp(stack) }
    private val dragon = UserIdentity(login = "dragon", displayName = "Dragon Admin", email = "dragon@example.org")

    @Test
    fun `takes the user from the ID token when there is no user info endpoint`() =
        runTest {
            stack.metadata = mapOf("userinfo_endpoint" to null)
            stack.identityClaims = USER_CLAIMS

            app.signIn()

            assertEquals(SessionState.SignedIn(dragon), app.state())
            assertEquals(emptyList<Any>(), stack.requestsTo("/userinfo"))
        }

    @Test
    fun `takes the user from the ID token when the user info gives nothing`() =
        runTest {
            stack.identityClaims = USER_CLAIMS
            for (answer in listOf(MockResponse(code = 401), json("eyJ.signed.answer"), json("""{"sub":"user-1"}"""))) {
                stack.override = { request -> answer.takeIf { request.url.encodedPath == "/userinfo" } }

                app.signIn()

                assertEquals(SessionState.SignedIn(dragon), app.state())
            }
        }

    @Test
    fun `gives the access token to no user info endpoint of a third server`() =
        runTest {
            stack.metadata = mapOf("userinfo_endpoint" to JsonPrimitive("${stack.relayUrl}/userinfo"))
            stack.identityClaims = USER_CLAIMS

            app.signIn()

            assertEquals(emptyList<Any>(), stack.relayRequests)
            assertEquals(SessionState.SignedIn(dragon), app.state())

            stack.identityClaims = mapOf("sub" to null)
            assertLoginFails("The provider gave no ID token for this login")
        }

    @Test
    fun `refuses the user info of another user`() =
        runTest {
            stack.override = { request ->
                json("""{"sub":"user-2"}""").takeIf { request.url.encodedPath == "/userinfo" }
            }

            assertLoginFails("The user info is not for the user of the ID token")
        }

    @Test
    fun `names the user by the email address or the subject without a user name`() =
        runTest {
            stack.metadata = mapOf("userinfo_endpoint" to null)
            val names =
                mapOf(mapOf("email" to JsonPrimitive("d@example.org")) to "d@example.org", NO_CLAIMS to "user-1")

            names.forEach { (claims, name) ->
                stack.identityClaims = claims
                app.signIn()
                assertEquals(name, (app.state() as SessionState.SignedIn).user.login)
            }
        }

    @Test
    fun `accepts a redirect without an issuer when the provider does not promise one`() =
        runTest {
            stack.metadata = mapOf("authorization_response_iss_parameter_supported" to null)
            val callback = app.callback()

            val forged = callback.replace(oldValue = "iss=https", newValue = "iss=https%3A%2F%2Fevil")
            assertEquals(LoginResult.StateMismatch, app.sessions.completeLogin(forged))
            assertEquals(LoginResult.SignedIn, app.sessions.completeLogin(callback.replace(Regex("iss=[^&]*&"), "")))
        }

    @Test
    fun `accepts one audience and a list of audiences`() =
        runTest {
            val list = JsonArray(listOf(JsonPrimitive("other"), JsonPrimitive("dragoneye")))
            listOf(JsonPrimitive("dragoneye"), list).forEach { audience ->
                stack.identityClaims = mapOf("aud" to audience)
                app.signIn()
            }

            stack.identityClaims = mapOf("aud" to JsonArray(listOf(JsonPrimitive("other"))))
            assertLoginFails("The provider gave no ID token for this login")
        }

    @Test
    fun `without a refresh token the session lasts until Grafana refuses the token`() =
        runTest {
            stack.tokenFields = mapOf("refresh_token" to null)
            app.signIn()
            app.clock.advance(1.days)
            assertTrue(app.get() is Outcome.Success)

            stack.revokeAccess()

            assertEquals(Outcome.Failure(StackError.SignedOut), app.get())
            assertEquals(SessionState.SignedOut, app.state())
            assertEquals(1, stack.requestsTo(TOKEN_PATH).size)
        }

    @Test
    fun `signs out when the provider has no revocation endpoint or gave no refresh token`() =
        runTest {
            stack.metadata = mapOf("revocation_endpoint" to null)
            app.signIn().sessions.signOut(stack.profile.id)
            stack.metadata = emptyMap()
            stack.tokenFields = mapOf("refresh_token" to null)
            app.signIn().sessions.signOut(stack.profile.id)

            assertEquals(SessionState.SignedOut, app.state())
            assertEquals(emptyList<Any>(), stack.requestsTo(SimulatedStack.REVOCATION_PATH))
            assertEquals(emptyList<String>(), app.logger.lines)
        }

    @Test
    fun `refuses a login without an ID token or with an expired one`() =
        runTest {
            stack.tokenFields = mapOf("id_token" to null)
            assertLoginFails("The provider gave no ID token for this login")
            stack.tokenFields = emptyMap()

            stack.identityClaims = mapOf("exp" to null)
            assertLoginFails("The provider gave no ID token for this login")

            stack.identityClaims = mapOf("exp" to JsonPrimitive(app.clock.instant().epochSecond - 3600))
            assertLoginFails("The ID token is expired. Is the clock of this device correct?")
        }

    @Test
    fun `a small difference of the clocks does not stop the login`() =
        runTest {
            stack.identityClaims = mapOf("exp" to JsonPrimitive(app.clock.instant().epochSecond - 60.5))

            app.signIn()
        }

    @Test
    fun `sends the scopes and the parameters of the profile`() =
        runTest {
            stack.metadata = mapOf("authorization_endpoint" to JsonPrimitive("${stack.base}/authorize?tenant=a"))
            val login =
                LoginMethod.Oidc(
                    issuer = stack.base,
                    clientId = "dragoneye",
                    scopes = listOf("openid", "api://grafana/read"),
                    parameters = mapOf("prompt" to "consent", "audience" to "https://grafana.example.org/?a&b"),
                )

            val page = app.authorizationUrl(stack.profile.copy(login = login)).toHttpUrl()

            val expected =
                mapOf(
                    "tenant" to "a",
                    "scope" to "openid api://grafana/read",
                    "prompt" to "consent",
                    "audience" to "https://grafana.example.org/?a&b",
                )
            assertEquals(expected, expected.mapValues { (name) -> page.queryParameterValues(name).single() })
        }

    @Test
    fun `uses only the redirect URI of the profile`() =
        runTest {
            val addresses =
                mapOf(
                    RedirectUri.SINGLE_SLASH to "org.dr460nf1r3.dragoneye:/oauth2redirect",
                    RedirectUri.DOUBLE_SLASH to "org.dr460nf1r3.dragoneye://oauth2redirect",
                )

            addresses.forEach { (redirect, address) ->
                val login = LoginMethod.Oidc(issuer = stack.base, clientId = "dragoneye", redirect = redirect)
                val url = app.authorizationUrl(stack.profile.copy(login = login))
                assertEquals(address, url.toHttpUrl().queryParameter("redirect_uri"))

                val answer = stack.approve(url).substringAfter('?')
                val other = (addresses - redirect).values.single()
                assertEquals(LoginResult.StateMismatch, app.sessions.completeLogin("$other?$answer"))
                assertEquals(LoginResult.SignedIn, app.sessions.completeLogin("$address?$answer"))
                assertEquals(address, formOf(stack.requestsTo(TOKEN_PATH).last())["redirect_uri"])
            }
        }

    @Test
    fun `refuses a parameter that the app sets itself`() =
        runTest {
            val reserved =
                "client_id redirect_uri state nonce code_challenge code_challenge_method response_type scope " +
                    "response_mode request request_uri"

            reserved.split(' ').forEach { name ->
                val login =
                    LoginMethod.Oidc(issuer = stack.base, clientId = "dragoneye", parameters = mapOf(name to "x"))

                val outcome = app.sessions.beginLogin(stack.profile.copy(login = login))

                val error = StackError.Malformed("The profile must not set the parameter $name")
                assertEquals(Outcome.Failure(error), outcome)
            }
        }

    @Test
    fun `refuses scopes without openid`() =
        runTest {
            val login = LoginMethod.Oidc(issuer = stack.base, clientId = "dragoneye", scopes = listOf("profile"))

            val outcome = app.sessions.beginLogin(stack.profile.copy(login = login))

            assertEquals(
                Outcome.Failure(StackError.Malformed("The scopes of the profile must contain openid")),
                outcome,
            )
        }

    @Test
    fun `an expired refresh token ends the session with each status of the provider`() =
        runTest {
            listOf(400, 401).forEach { status ->
                stack.override = { null }
                app.signIn()
                app.clock.advance(1.hours)
                val refusal = MockResponse(code = status, body = """{"error":"invalid_grant"}""")
                stack.override = { request -> refusal.takeIf { request.url.encodedPath == TOKEN_PATH } }

                assertEquals(Outcome.Failure(StackError.SignedOut), app.get())
                assertEquals(SessionState.SignedOut, app.state())
            }
        }

    private suspend fun assertLoginFails(detail: String) {
        val result = app.sessions.completeLogin(app.callback())

        assertEquals(LoginResult.Failed(StackError.Malformed(detail)), result)
    }

    private companion object {
        val NO_CLAIMS = emptyMap<String, JsonPrimitive>()
        val USER_CLAIMS =
            mapOf(
                "preferred_username" to JsonPrimitive("dragon"),
                "name" to JsonPrimitive("Dragon Admin"),
                "email" to JsonPrimitive("dragon@example.org"),
            )
    }
}
