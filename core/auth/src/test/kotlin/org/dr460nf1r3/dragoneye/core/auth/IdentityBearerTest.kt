package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.auth.SimulatedStack.Companion.TOKEN_PATH
import org.dr460nf1r3.dragoneye.core.model.BearerToken
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The access token lives for an hour here and the ID token for ten minutes. */
class IdentityBearerTest {
    @get:Rule
    internal val stack = SimulatedStack()
    private val app by lazy { TestApp(stack) }
    private val profile by lazy {
        stack.profile
            .copy(login = LoginMethod.Oidc(issuer = stack.base, clientId = "dragoneye", bearer = BearerToken.ID))
    }

    @Before
    fun renewIdentity() {
        stack.isIdentityRenewed = true
    }

    @Test
    fun `sends the ID token to Grafana`() =
        runTest {
            app.signIn(profile)

            assertTrue(app.get(profile = profile) is Outcome.Success)
            assertFalse(sentToken(), sentToken() in stack.accessTokens)
        }

    @Test
    fun `renews shortly before the ID token expires`() =
        runTest {
            app.signIn(profile)
            app.clock.advance(8.minutes)
            app.get(profile = profile)
            val first = sentToken()
            assertEquals(0, refreshes())

            app.clock.advance(90.seconds)
            assertTrue(app.get(profile = profile) is Outcome.Success)
            assertEquals(1, refreshes())
            assertNotEquals(first, sentToken())

            app.get(profile = profile)
            assertEquals(1, refreshes())
        }

    @Test
    fun `renews when Grafana refuses the ID token`() =
        runTest {
            app.signIn(profile)
            stack.revokeAccess()

            assertTrue(app.get(profile = profile) is Outcome.Success)
        }

    @Test
    fun `a renewal without a new and valid ID token ends the session with its reason`() =
        runTest {
            val invalid =
                listOf<Map<String, JsonElement>>(
                    mapOf("sub" to JsonPrimitive("user-2")),
                    mapOf("aud" to JsonPrimitive("other")),
                    mapOf("iss" to JsonPrimitive("https://evil.example")),
                    mapOf("exp" to JsonPrimitive(1)),
                )
            assertRenewalFails { stack.isIdentityRenewed = false }
            stack.isIdentityRenewed = true
            invalid.forEach { claims -> assertRenewalFails { stack.identityClaims = claims } }
            assertRenewalFails { stack.tokenFields = mapOf("id_token" to JsonPrimitive(sentToken())) }
        }

    private suspend fun assertRenewalFails(change: () -> Unit) {
        stack.identityClaims = emptyMap()
        app.signIn(profile)
        app.get(profile = profile)
        app.clock.advance(9.minutes + 30.seconds)
        change()
        val before = stack.requests.count { it.url.encodedPath.startsWith("/grafana/") }

        val answer = app.get(profile = profile)

        val error = StackError.Malformed("The provider gave no valid ID token when the app renewed the session")
        assertEquals(Outcome.Failure(error), answer)
        assertEquals(before, stack.requests.count { it.url.encodedPath.startsWith("/grafana/") })
        assertEquals(SessionState.SignedOut, app.state())
        assertEquals(Outcome.Failure(StackError.SignedOut), app.get(profile = profile))
    }

    private fun sentToken() =
        stack
            .requests
            .last { it.url.encodedPath.startsWith("/grafana/") }
            .headers["Authorization"]
            .orEmpty()
            .removePrefix("Bearer ")

    private fun refreshes() = stack.requestsTo(TOKEN_PATH).size - 1
}
