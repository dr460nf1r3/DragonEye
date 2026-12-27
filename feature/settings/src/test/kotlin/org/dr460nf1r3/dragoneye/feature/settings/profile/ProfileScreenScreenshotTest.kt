package org.dr460nf1r3.dragoneye.feature.settings.profile

import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.ALERTS
import org.dr460nf1r3.dragoneye.feature.settings.DRAGON
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.LOGS
import org.dr460nf1r3.dragoneye.feature.settings.MAIN_PROMETHEUS
import org.dr460nf1r3.dragoneye.feature.settings.OLD_LOGS
import org.dr460nf1r3.dragoneye.feature.settings.OLD_PROMETHEUS
import org.dr460nf1r3.dragoneye.feature.settings.PHONE
import org.dr460nf1r3.dragoneye.feature.settings.PHONE_AT_NIGHT
import org.dr460nf1r3.dragoneye.feature.settings.captureScreen
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginState
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginStep
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileScreenScreenshotTest {
    private val signedIn =
        ProfileState.Content(
            profile = HOME,
            isActive = false,
            session = DRAGON,
            sources =
                SourcesState.Loaded(
                    prometheus = listOf(MAIN_PROMETHEUS, OLD_PROMETHEUS),
                    alertmanager = listOf(ALERTS),
                    loki = listOf(LOGS, OLD_LOGS),
                ),
        )
    private val signedOut =
        ProfileState.Content(
            profile = HOME,
            isActive = true,
            session = SessionState.SignedOut,
            sources = SourcesState.SignedOut,
        )

    @Test
    @Config(qualifiers = PHONE)
    fun `signed in`() = capture("Profile_light", signedIn)

    @Test
    @Config(qualifiers = PHONE_AT_NIGHT)
    fun `signed in at night`() = capture("Profile_dark", signedIn)

    @Test
    @Config(qualifiers = PHONE)
    fun `blocked by the local network permission`() =
        capture("Profile_blocked_light", signedOut, failure(StackError.LocalNetworkBlocked))

    @Test
    @Config(qualifiers = PHONE_AT_NIGHT)
    fun `refused by the server`() =
        capture("Profile_denied_dark", signedOut, LoginState.Ended(HOME.id, LoginResult.Denied("access_denied")))

    @Test
    @Config(qualifiers = PHONE)
    fun `waits for the browser`() =
        capture("Profile_browser_light", signedOut, LoginState.Running(HOME.id, LoginStep.BROWSER))

    @Test
    @Config(qualifiers = PHONE)
    fun `asks for the user name and the password`() =
        capture(
            "Profile_password_light",
            signedOut.copy(profile = HOME.copy(login = LoginMethod.Password)),
            LoginState.Ended(HOME.id, LoginResult.WrongCredentials),
        )

    @Test
    @Config(qualifiers = PHONE_AT_NIGHT)
    fun `asks for the token`() =
        capture("Profile_token_dark", signedOut.copy(profile = HOME.copy(login = LoginMethod.ServiceAccount)))

    private fun failure(error: StackError) = LoginState.Ended(HOME.id, LoginResult.Failed(error))

    private fun capture(
        name: String,
        state: ProfileState,
        login: LoginState = LoginState.Idle,
    ) = captureScreen(name) {
        ProfileScreen(state = state, login = login, onAction = {}, onBack = {})
    }
}
