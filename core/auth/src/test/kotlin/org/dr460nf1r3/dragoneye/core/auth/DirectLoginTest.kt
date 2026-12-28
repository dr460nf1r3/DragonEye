package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.dr460nf1r3.dragoneye.core.auth.credential.Credential
import org.dr460nf1r3.dragoneye.core.auth.credential.PasswordCredential
import org.dr460nf1r3.dragoneye.core.auth.credential.Secret
import org.dr460nf1r3.dragoneye.core.auth.credential.ServiceAccountToken
import org.dr460nf1r3.dragoneye.core.auth.session.StoredLogins
import org.dr460nf1r3.dragoneye.core.auth.session.StoredSession
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import org.junit.runners.Parameterized.Parameters
import java.util.Base64

/** The rules that the password and the token of a service account have in common. */
@RunWith(Parameterized::class)
internal class DirectLoginTest(
    private val login: Login,
) {
    @get:Rule
    val stack = SimulatedStack()
    private val app by lazy { TestApp(stack) }
    private val profile by lazy { stack.profile.copy(login = login.method) }

    @Test
    fun `asks Grafana for the user and signs each call`() =
        runTest {
            permit()

            assertEquals(LoginResult.SignedIn, signIn())

            assertEquals(SessionState.SignedIn(login.user), app.state())
            assertTrue(app.get("/api/search", profile) is Outcome.Success)
            assertEquals(listOf("/grafana/api/user", "/grafana/api/search"), stack.requests.map { it.url.encodedPath })
            assertEquals(List(2) { login.header }, stack.requests.map { it.headers["Authorization"] })
        }

    @Test
    fun `is still signed in after a restart`() =
        runTest {
            signInWithSuccess()

            assertTrue(app.restarted().get(profile = profile) is Outcome.Success)
        }

    @Test
    fun `stores nothing that Grafana refuses`() =
        runTest {
            assertEquals(LoginResult.WrongCredentials, signIn())

            assertEquals(SessionState.SignedOut, app.state())
            assertEquals("{}", app.savedText())
        }

    @Test
    fun `a fault of Grafana does not mean that the secret is wrong`() =
        runTest {
            permit()
            val faults =
                mapOf(
                    MockResponse(code = 503) to StackError.Server(503, null),
                    MockResponse(code = 302) to StackError.RedirectedToLogin("localhost"),
                    MockResponse(code = 403) to StackError.Forbidden(null),
                    MockResponse(body = "<html>") to
                        StackError.Malformed("Not the expected JSON at localhost/grafana/api/user"),
                )

            faults.forEach { (answer, error) ->
                stack.override = { answer }
                assertEquals(LoginResult.Failed(error), signIn())
                assertEquals(SessionState.SignedOut, app.state())
            }
        }

    @Test
    fun `the session ends when Grafana refuses the secret later`() =
        runTest {
            signInWithSuccess()
            stack.grafanaUsers.clear()

            assertEquals(Outcome.Failure(StackError.SignedOut), app.get(profile = profile))

            assertEquals(SessionState.SignedOut, app.state())
            val sent = stack.requests.size
            assertEquals(Outcome.Failure(StackError.SignedOut), app.get(profile = profile))
            assertEquals(sent, stack.requests.size)
        }

    @Test
    fun `keeps the session when Grafana has a fault`() =
        runTest {
            signInWithSuccess()
            stack.override = { MockResponse(code = 503) }
            assertEquals(Outcome.Failure(StackError.Server(503, null)), app.get(profile = profile))

            stack.override = { null }

            assertTrue(app.get(profile = profile) is Outcome.Success)
        }

    @Test
    fun `sign-out deletes the secret and sends nothing`() =
        runTest {
            signInWithSuccess()
            assertTrue(app.savedText(), login.secret in app.savedText())
            val sent = stack.requests.size

            app.sessions.signOut(profile.id)

            assertEquals(SessionState.SignedOut, app.state())
            assertFalse(app.savedText(), login.secret in app.savedText())
            assertEquals(sent, stack.requests.size)
        }

    @Test
    fun `another login method or another Grafana never gets the secret`() =
        runTest {
            val changed =
                (Login.entries.map { it.method } + stack.profile.login - login.method)
                    .map { profile.copy(login = it) } + profile.copy(grafanaUrl = stack.base)

            changed.forEach { other ->
                signInWithSuccess()
                val sent = stack.requests.size

                assertEquals("$other", Outcome.Failure(StackError.SignedOut), app.get(profile = other))

                assertEquals("$other", sent, stack.requests.size)
                assertEquals("$other", SessionState.SignedOut, app.state())
            }
        }

    @Test
    fun `keeps the session when only the name of the profile changed`() =
        runTest {
            signInWithSuccess()

            assertTrue(app.get(profile = profile.copy(name = "Renamed")) is Outcome.Success)
        }

    @Test
    fun `the login method of the profile decides which login works`() =
        runTest {
            permit()

            assertTrue(app.sessions.beginLogin(profile) is Outcome.Failure)
            (Login.entries.map { it.method } + stack.profile.login - login.method).forEach { method ->
                val result = login.signIn(app.sessions, profile.copy(login = method))
                assertTrue("$method: $result", result is LoginResult.Failed)
            }

            assertEquals(emptyList<Any>(), stack.requests)
            assertEquals(SessionState.SignedOut, app.state())
        }

    @Test
    fun `ends a browser login that waits for the same profile`() =
        runTest {
            permit()
            val callback = app.callback()
            signIn()

            assertEquals(LoginResult.StateMismatch, app.sessions.completeLogin(callback))
            assertEquals(SessionState.SignedIn(login.user), app.state())
        }

    @Test
    fun `never sends the secret without encryption`() =
        runTest {
            permit()
            MockWebServer().use { plain ->
                plain.start()
                val address = "http://localhost:${plain.port}"

                val result = login.signIn(app.sessions, profile.copy(grafanaUrl = address))

                assertEquals(LoginResult.Failed(StackError.Unreachable), result)
                assertEquals(0, plain.requestCount)
            }
        }

    @Test
    fun `gives a typed error when the session cannot be saved`() =
        runTest {
            permit()
            val broken = TestApp(stack, storage = BrokenStorage)

            val result = login.signIn(broken.sessions, profile)

            assertEquals(LoginResult.Failed(StackError.StorageFailed), result)
        }

    @Test
    fun `the secret is not in the log or in a text form`() =
        runTest {
            permit()
            val results = listOf(signIn(), app.get(profile = profile))
            stack.grafanaUsers.clear()
            val refused = app.get(profile = profile)
            val session = StoredSession(profile, login.user, login.credential)

            assertTrue("The end of the session is not in the log", app.logger.lines.isNotEmpty())
            val texts = app.logger.lines + "$results $refused" + "${StoredLogins(mapOf(profile.id to session))}"
            assertEquals(
                emptyList<String>(),
                texts.filter { login.secret in it || login.header.substringAfter(' ') in it },
            )
        }

    private fun permit() {
        stack.grafanaUsers[login.header] = login.answer
    }

    private suspend fun signInWithSuccess() {
        permit()
        assertEquals(LoginResult.SignedIn, signIn())
    }

    private suspend fun signIn(): LoginResult = login.signIn(app.sessions, profile)

    /** The [user] is what the [answer] of Grafana says. The user name and the password are not ASCII. */
    internal enum class Login(
        val method: LoginMethod,
        val secret: String,
        val header: String,
        val answer: String,
        val user: UserIdentity,
    ) {
        PASSWORD(
            method = LoginMethod.Password,
            secret = "pass:wörd€",
            header = "Basic ${Base64.getEncoder().encodeToString("jürgen:pass:wörd€".encodeToByteArray())}",
            answer = """{"id":3,"login":"jürgen","name":"Jürgen","email":"j@example.org","isGrafanaAdmin":false}""",
            user = UserIdentity(login = "jürgen", displayName = "Jürgen", email = "j@example.org"),
        ) {
            override val credential = PasswordCredential("jürgen", Secret(secret))

            override suspend fun signIn(
                sessions: Sessions,
                profile: Profile,
            ) = sessions.signIn(profile, userName = "jürgen", password = secret)
        },
        SERVICE_ACCOUNT(
            method = LoginMethod.ServiceAccount,
            secret = "glsa_token-of-the-test",
            header = "Bearer glsa_token-of-the-test",
            answer = """{"id":0,"login":"sa-1-phone","name":"phone","email":"sa-1-phone"}""",
            user = UserIdentity(login = "sa-1-phone", displayName = "phone", email = null),
        ) {
            override val credential = ServiceAccountToken(Secret(secret))

            override suspend fun signIn(
                sessions: Sessions,
                profile: Profile,
            ) = sessions.signInWithToken(profile, secret)
        }, ;

        abstract val credential: Credential

        abstract suspend fun signIn(
            sessions: Sessions,
            profile: Profile,
        ): LoginResult
    }

    companion object {
        @JvmStatic
        @Parameters(name = "{0}")
        fun logins(): List<Login> = Login.entries
    }
}
