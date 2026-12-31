package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.DRAGON
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.LOGS
import org.dr460nf1r3.dragoneye.feature.settings.MAIN_PROMETHEUS
import org.dr460nf1r3.dragoneye.feature.settings.OLD_LOGS
import org.dr460nf1r3.dragoneye.feature.settings.OLD_PROMETHEUS
import org.dr460nf1r3.dragoneye.feature.settings.WORK
import org.dr460nf1r3.dragoneye.feature.settings.login.Credentials
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginState
import org.dr460nf1r3.dragoneye.feature.settings.offline.BackgroundRefreshViewModel
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeOfflineStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.FakeStorageKey
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProfileFlowTest {
    @get:Rule
    val compose = createComposeRule()

    private val profiles = FakeProfileStore(HOME, WORK)
    private val sessions = FakeSessions()
    private val storageKey = FakeStorageKey { sessions.setState(HOME.id, SessionState.SignedOut) }
    private val catalog =
        FakeDashboardCatalog().apply { sources += listOf(MAIN_PROMETHEUS, OLD_PROMETHEUS, LOGS, OLD_LOGS) }
    private var login by mutableStateOf<LoginState>(LoginState.Idle)
    private val signIns = mutableListOf<Profile>()
    private val submits = mutableListOf<Credentials>()
    private val haptics = FeltHaptics()
    private var backs = 0

    @Before
    fun openProfile() {
        val viewModel =
            ProfileViewModel(
                id = HOME.id.value,
                profiles = profiles,
                sessions = sessions,
                catalog = catalog,
                storageKey = storageKey,
            )
        val background = BackgroundRefreshViewModel(HOME.id.value, FakeOfflineStore())
        compose.setContent {
            Themed(haptics = haptics) {
                ProfileRoute(
                    id = HOME.id.value,
                    login = login,
                    onSignIn = signIns::add,
                    onSubmit = { _, credentials -> submits += credentials },
                    onConsumeLogin = { login = LoginState.Idle },
                    onEdit = {},
                    onBack = { backs += 1 },
                    viewModel = viewModel,
                    background = background,
                )
            }
        }
    }

    @Test
    fun `each end of a login has its own message`() {
        mapOf(
            LoginResult.Cancelled to "Login cancelled",
            LoginResult.Denied("access_denied") to "The OIDC provider refused the login with the code access_denied.",
            LoginResult.StateMismatch to "Login not accepted",
            LoginResult.Failed(StackError.UntrustedCertificate) to "Certificate not trusted",
        ).forEach { (result, text) ->
            login = LoginState.Ended(HOME.id, result)

            compose.onNodeWithText(text).assertIsDisplayed()
        }
        login = LoginState.NoBrowser(HOME.id)
        compose.onNodeWithText("No browser").assertIsDisplayed()
    }

    @Test
    fun `the user takes back the permission for the server of a feed`() =
        runTest {
            profiles.save(HOME.copy(feedHosts = setOf("a.example.org", "b.example.org")))

            compose
                .onNodeWithContentDescription("Do not load feeds from a.example.org any more")
                .performScrollTo()
                .performClick()

            assertEquals(HOME.copy(feedHosts = setOf("b.example.org")), profiles.profiles.first().first())
        }

    @Test
    fun `a profile with a password has a form and explains a refusal`() =
        runTest {
            profiles.save(HOME.copy(login = LoginMethod.Password))

            compose.onNodeWithText("User name").performTextInput("dragon")
            compose.onNodeWithText("Password").performTextInput("example")
            compose.onNodeWithText("Sign in").performScrollTo().performClick()
            assertEquals(
                listOf<Credentials>(Credentials.UserPassword(userName = "dragon", password = "example")),
                submits,
            )

            login = LoginState.Ended(HOME.id, LoginResult.WrongCredentials)
            compose.onNodeWithText("Wrong user name or password").performScrollTo().assertIsDisplayed()
        }

    @Test
    fun `a profile with a token explains a refusal in other words`() =
        runTest {
            profiles.save(HOME.copy(login = LoginMethod.ServiceAccount))
            login = LoginState.Ended(HOME.id, LoginResult.WrongCredentials)

            compose.onNodeWithText("Token not accepted").performScrollTo().assertIsDisplayed()
        }

    @Test
    fun `the login of another profile is not shown`() {
        login = LoginState.Ended(WORK.id, LoginResult.Cancelled)

        compose.onNodeWithText("Login cancelled").assertDoesNotExist()
    }

    @Test
    fun `the user signs in and sees the account`() {
        compose.onNodeWithText("Sign in").performClick()
        assertEquals(listOf(HOME), signIns)

        sessions.setState(HOME.id, DRAGON)
        login = LoginState.Ended(HOME.id, LoginResult.SignedIn)

        compose.onNodeWithText("Signed in as Dragon").assertIsDisplayed()
        assertEquals(listOf(HapticFeedbackType.Confirm), haptics.felt)
        assertEquals(LoginState.Idle, compose.runOnIdle { login })
    }

    @Test
    fun `the user chooses another data source`() =
        runTest {
            sessions.setState(HOME.id, DRAGON)

            compose.onNodeWithText("Old Prometheus").performScrollTo().performClick()
            compose.waitForIdle()

            assertEquals(
                OLD_PROMETHEUS.uid,
                profiles.profiles
                    .first()
                    .first()
                    .prometheusUid,
            )
        }

    @Test
    fun `the user chooses another Loki data source, and then none`() =
        runTest {
            sessions.setState(HOME.id, DRAGON)

            compose.onNodeWithText("Old Loki").performScrollTo().performClick()
            compose.waitForIdle()
            assertEquals(HOME.copy(lokiUid = OLD_LOGS.uid), profiles.profiles.first().first())

            compose
                .onAllNodesWithText("None")
                .onLast()
                .performScrollTo()
                .performClick()
            compose.waitForIdle()
            assertEquals(HOME.copy(lokiUid = null, isLokiDeclined = true), profiles.profiles.first().first())
        }

    /** The page is longer than the window. */
    @Test
    fun `the user signs out with the button below the data sources`() =
        runTest {
            sessions.setState(HOME.id, DRAGON)

            compose
                .onNodeWithText("Sign out")
                .performScrollTo()
                .assertIsDisplayed()
                .performClick()
            compose.waitForIdle()

            assertEquals(SessionState.SignedOut, sessions.state(HOME.id).first())
        }

    /** A busy Keystore gives an unreadable login too, and the login comes back then. */
    @Test
    fun `only a lost key gives the way to delete the encrypted data`() {
        sessions.setState(HOME.id, SessionState.Unreadable)
        compose.onNodeWithText("Delete encrypted data").assertDoesNotExist()

        storageKey.missing.value = true
        compose.onNodeWithText("Delete encrypted data").performScrollTo().assertIsDisplayed()

        sessions.setState(HOME.id, DRAGON)
        compose.onNodeWithText("Delete encrypted data").assertDoesNotExist()
    }

    @Test
    fun `the encrypted data is only deleted after a confirmation, and the user can sign in again`() {
        sessions.setState(HOME.id, SessionState.Unreadable)
        storageKey.missing.value = true
        compose.onNodeWithText("Delete encrypted data").performScrollTo().performClick()
        compose.onNodeWithText("Keep").performClick()
        compose.onNodeWithText("Keep").assertDoesNotExist()
        assertEquals(true, storageKey.missing.value)

        storageKey.error = StackError.StorageFailed
        compose.onNodeWithText("Delete encrypted data").performScrollTo().performClick()
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText("Not saved").performScrollTo().assertIsDisplayed()

        storageKey.error = null
        compose.onNodeWithText("Delete encrypted data").performScrollTo().performClick()
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText("Signed out").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Delete encrypted data").assertDoesNotExist()
    }

    @Test
    fun `a profile is only deleted after a confirmation`() =
        runTest {
            compose.onNodeWithContentDescription("Delete profile").performClick()
            compose.onNodeWithText("Keep").performClick()
            assertEquals(listOf(HOME, WORK), profiles.profiles.first())

            compose.onNodeWithContentDescription("Delete profile").performClick()
            compose.onNodeWithText("Delete").performClick()
            compose.waitForIdle()

            assertEquals(listOf(WORK), profiles.profiles.first())
            assertEquals(1, backs)
        }
}
