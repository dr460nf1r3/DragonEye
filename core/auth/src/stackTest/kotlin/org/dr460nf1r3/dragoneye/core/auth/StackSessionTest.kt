package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import org.dr460nf1r3.dragoneye.core.model.BearerToken
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.RedirectUri
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.stack.ScriptedBrowser
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

/** Authelia 4.39 answers a refresh token of a session that it ended before with status 500, not `invalid_grant`. */
class StackSessionTest {
    private val device = StackDevice()

    @Test
    fun `signs in and calls Grafana as that user`() =
        runTest {
            assertEquals(LoginResult.SignedIn, device.signIn(StackUser.EDITOR))

            val user = UserIdentity(login = "editor", displayName = "Dragon Editor", email = "editor@dragoneye.test")
            assertEquals(SessionState.SignedIn(user), device.state())
            assertEquals("editor", device.readUser().login())
        }

    @Test
    fun `signs in with the redirect URI with two slashes`() =
        runTest {
            val login =
                LoginMethod.Oidc(issuer = TestStack.issuer, clientId = "dragoneye", redirect = RedirectUri.DOUBLE_SLASH)
            val device = StackDevice(profile = TestStack.profile.copy(login = login))

            assertEquals(LoginResult.SignedIn, device.signIn(StackUser.VIEWER))
            assertEquals("viewer", device.readUser().login())
        }

    @Test
    fun `gives the same result for the same redirect`() =
        runTest {
            val callback = ScriptedBrowser(StackUser.VIEWER).authorize(device.authorizationUrl())

            val results = List(2) { device.sessions.completeLogin(callback) }

            assertEquals(List(2) { LoginResult.SignedIn }, results)
        }

    @Test
    fun `refuses the redirect of another login and accepts the right one`() =
        runTest {
            val other = ScriptedBrowser(StackUser.DRAGON).authorize(StackDevice().authorizationUrl())
            val callback = ScriptedBrowser(StackUser.VIEWER).authorize(device.authorizationUrl())

            assertEquals(LoginResult.StateMismatch, device.sessions.completeLogin(other))
            assertEquals(SessionState.SignedOut, device.state())
            assertEquals(LoginResult.SignedIn, device.sessions.completeLogin(callback))
        }

    /** Authelia refuses this request itself, because a browser without a session cannot answer without a page. */
    @Test
    fun `reports a login that Authelia refuses`() =
        runTest {
            val request = Request.Builder().url("${device.authorizationUrl()}&prompt=none").build()
            val redirect =
                TestStack
                    .client()
                    .newCall(request)
                    .execute()
                    .use { it.header("Location").orEmpty() }

            assertEquals(LoginResult.Denied("login_required"), device.sessions.completeLogin(redirect))
            assertEquals(SessionState.SignedOut, device.state())
        }

    @Test
    fun `parallel calls renew an expired token once and the next renewal works`() =
        runTest {
            device.signIn(StackUser.VIEWER)
            val first = device.bearer()

            val later = device.later()
            val answers = List(5) { async { later.readUser() } }.awaitAll()
            val second = device.bearer()

            assertEquals(List(5) { "viewer" }, answers.map { it.login() })
            assertNotEquals(first, second)
            assertEquals(
                "viewer",
                device
                    .later()
                    .later()
                    .readUser()
                    .login(),
            )
        }

    @Test
    fun `renews a token that Grafana refuses`() =
        runTest {
            device.signIn(StackUser.VIEWER)
            device.changeBearer { it.dropLast(8) + "AAAAAAAA" }

            assertEquals("viewer", device.readUser().login())
        }

    /** Grafana of the stack only accepts the access token, so this proves the renewal and not the access. */
    @Test
    fun `renews the ID token that a profile sends to Grafana`() =
        runTest {
            val login = LoginMethod.Oidc(issuer = TestStack.issuer, clientId = "dragoneye", bearer = BearerToken.ID)
            val device = StackDevice(profile = TestStack.profile.copy(login = login))
            assertEquals(LoginResult.SignedIn, device.signIn(StackUser.VIEWER))
            val first = device.bearer()

            val answer = device.later(Duration.ofMinutes(59).plusSeconds(30)).readUser()

            assertEquals(401, ((answer as? Outcome.Failure)?.error as? StackError.Server)?.status)
            assertNotEquals(first, device.bearer())
        }

    @Test
    fun `signs out when Authelia sees a refresh token again and ends the newer session too`() =
        runTest {
            device.signIn(StackUser.VIEWER)
            val before = device.readFile()
            assertEquals("viewer", device.later().readUser().login())
            val renewed = device.readFile()

            device.changeFile { before }
            assertEquals(Outcome.Failure(StackError.SignedOut), device.later().readUser())
            assertEquals(SessionState.SignedOut, device.state())

            device.changeFile { renewed }
            device.later().later().assertRevoked()
        }

    @Test
    fun `sign-out revokes the refresh token on the server`() =
        runTest {
            device.signIn(StackUser.VIEWER)
            val before = device.readFile()

            device.sessions.signOut(TestStack.profile.id)
            assertEquals(SessionState.SignedOut, device.state())
            assertEquals(Outcome.Failure(StackError.SignedOut), device.readUser())

            device.changeFile { before }
            device.later().assertRevoked()
        }

    private suspend fun StackDevice.assertRevoked() {
        val answer = readUser()
        assertTrue("$answer", answer == Outcome.Failure(StackError.SignedOut) || answer.isServerFault())
    }

    private fun Outcome<ApiResponse>.isServerFault() =
        ((this as? Outcome.Failure)?.error as? StackError.Server)?.status == 500

    private suspend fun StackDevice.bearer() = readFile().credential().getValue("bearer")

    private suspend fun StackDevice.changeBearer(change: (String) -> String) =
        changeFile { file ->
            val credential = file.credential()
            val bearer = JsonPrimitive(change(credential.getValue("bearer").jsonPrimitive.content))
            val session = JsonObject(file.session() + ("credential" to JsonObject(credential + ("bearer" to bearer))))
            JsonObject(file + ("sessions" to JsonObject(mapOf(TestStack.profile.id.value to session))))
        }

    private fun JsonObject.credential(): JsonObject = session().getValue("credential").jsonObject

    private fun JsonObject.session(): JsonObject {
        val sessions = getValue("sessions").jsonObject
        return sessions.getValue(TestStack.profile.id.value).jsonObject
    }
}
