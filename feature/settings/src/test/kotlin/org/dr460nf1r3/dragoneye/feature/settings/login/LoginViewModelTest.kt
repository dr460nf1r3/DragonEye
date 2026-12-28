package org.dr460nf1r3.dragoneye.feature.settings.login

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private const val REDIRECT = "org.dr460nf1r3.dragoneye:/oauth2redirect?code=1&state=2"

class LoginViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val sessions = FakeSessions()
    private val savedState = SavedStateHandle()
    private val login = LoginViewModel(sessions, savedState)

    @Test
    fun `a login goes through the browser and ends signed in`() =
        runTest {
            login.requests.test {
                login.start(HOME)

                assertEquals("https://auth.example.org/authorize", awaitItem().authorizationUrl)
            }
            assertEquals(LoginState.Running(HOME.id, LoginStep.BROWSER), login.state.value)

            login.complete(REDIRECT)

            assertEquals(LoginState.Ended(HOME.id, LoginResult.SignedIn), login.state.value)
            assertEquals(listOf(REDIRECT), sessions.callbacks)
        }

    @Test
    fun `a login that cannot start says why and opens no browser`() =
        runTest {
            sessions.loginRequest = Outcome.Failure(StackError.LocalNetworkBlocked)

            login.start(HOME)

            val expected = LoginState.Ended(HOME.id, LoginResult.Failed(StackError.LocalNetworkBlocked))
            assertEquals(expected, login.state.value)
            login.requests.test { expectNoEvents() }
        }

    @Test
    fun `a closed browser cancels the login`() {
        login.start(HOME)

        login.cancel()

        assertEquals(LoginState.Ended(HOME.id, LoginResult.Cancelled), login.state.value)
    }

    @Test
    fun `the redirect wins when the browser also reports that it was closed`() {
        login.start(HOME)
        login.cancel()
        login.complete(REDIRECT)
        assertEquals(LoginState.Ended(HOME.id, LoginResult.SignedIn), login.state.value)

        login.start(HOME)
        login.complete(REDIRECT)
        login.cancel()
        assertEquals(LoginState.Ended(HOME.id, LoginResult.SignedIn), login.state.value)
    }

    @Test
    fun `the login continues after Android ended the app`() {
        login.start(HOME)

        val restarted = LoginViewModel(sessions, savedState)
        assertEquals(LoginState.Running(HOME.id, LoginStep.BROWSER), restarted.state.value)
        restarted.complete(REDIRECT)

        assertEquals(LoginState.Ended(HOME.id, LoginResult.SignedIn), restarted.state.value)
    }

    @Test
    fun `a password and a token go to Grafana without a browser`() =
        runTest {
            sessions.loginResult = LoginResult.WrongCredentials

            val password = Credentials.UserPassword(userName = "dragon", password = "example")
            login.signIn(HOME.copy(login = LoginMethod.Password), password)
            assertEquals(LoginState.Ended(HOME.id, LoginResult.WrongCredentials), login.state.value)

            login.signIn(HOME.copy(login = LoginMethod.ServiceAccount), Credentials.ServiceAccountToken("sample"))
            assertEquals(LoginState.Ended(HOME.id, LoginResult.WrongCredentials), login.state.value)

            assertEquals(listOf("dragon" to "example"), sessions.passwordLogins)
            assertEquals(listOf("sample"), sessions.tokenLogins)
            assertEquals("no saved state", emptySet<String>(), savedState.keys())
            login.requests.test { expectNoEvents() }
        }

    @Test
    fun `a profile with a password never opens the browser`() =
        runTest {
            login.start(HOME.copy(login = LoginMethod.Password))

            assertEquals(LoginState.Idle, login.state.value)
            login.requests.test { expectNoEvents() }
        }

    @Test
    fun `an ended login does not come back after a restart`() {
        login.start(HOME)
        login.complete(REDIRECT)

        assertEquals(LoginState.Idle, LoginViewModel(sessions, savedState).state.value)
    }

    @Test
    fun `a phone without a browser gets a message`() {
        login.start(HOME)

        login.reportMissingBrowser()

        assertEquals(LoginState.NoBrowser(HOME.id), login.state.value)
    }

    @Test
    fun `a redirect of an unknown login is visible for each profile`() {
        sessions.loginResult = LoginResult.StateMismatch

        login.complete(REDIRECT)

        assertEquals(LoginState.Ended(null, LoginResult.StateMismatch), login.state.value.about(HOME.id))
    }

    @Test
    fun `a foreign redirect does not end the login in the browser`() {
        login.start(HOME)
        sessions.loginResult = LoginResult.StateMismatch

        login.complete("$REDIRECT-of-another-app")
        assertEquals(LoginState.Running(HOME.id, LoginStep.BROWSER), login.state.value)

        sessions.loginResult = LoginResult.SignedIn
        login.complete(REDIRECT)
        assertEquals(LoginState.Ended(HOME.id, LoginResult.SignedIn), login.state.value)
    }

    @Test
    fun `a foreign redirect does not stop the check of a password`() {
        val answer = CompletableDeferred<LoginResult>()
        val slow =
            object : Sessions by sessions {
                override suspend fun signIn(
                    profile: Profile,
                    userName: String,
                    password: String,
                ) = answer.await()
            }
        val login = LoginViewModel(slow, savedState)
        sessions.loginResult = LoginResult.StateMismatch
        login
            .signIn(
                HOME.copy(login = LoginMethod.Password),
                Credentials.UserPassword(userName = "dragon", password = "example"),
            )

        login.complete(REDIRECT)
        assertEquals(LoginState.Running(HOME.id, LoginStep.CREDENTIALS), login.state.value)
        answer.complete(LoginResult.SignedIn)

        assertEquals(LoginState.Ended(HOME.id, LoginResult.SignedIn), login.state.value)
    }

    @Test
    fun `the end of a login disappears once it was shown, but a running login does not`() {
        login.start(HOME)
        login.consumeEnd()
        assertEquals(LoginState.Running(HOME.id, LoginStep.BROWSER), login.state.value)

        login.cancel()
        login.consumeEnd()
        assertEquals(LoginState.Idle, login.state.value)
    }
}
