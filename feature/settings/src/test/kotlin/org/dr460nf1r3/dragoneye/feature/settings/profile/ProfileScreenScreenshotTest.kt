package org.dr460nf1r3.dragoneye.feature.settings.profile

import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.ALERTS
import org.dr460nf1r3.dragoneye.feature.settings.DRAGON
import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.LOGS
import org.dr460nf1r3.dragoneye.feature.settings.MAIN_PROMETHEUS
import org.dr460nf1r3.dragoneye.feature.settings.OLD_LOGS
import org.dr460nf1r3.dragoneye.feature.settings.OLD_PROMETHEUS
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginState
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginStep
import org.dr460nf1r3.dragoneye.feature.settings.offline.BackgroundRefresh
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// The page of a profile with three data sources is longer than a window, so it scrolls and an image would cut it.
private const val TALL_DAY = "w400dp-h1050dp-notnight-xhdpi"
private const val TALL_NIGHT = "w400dp-h1050dp-night-xhdpi"
private const val TALL_WIDE = "w900dp-h1050dp-notnight-xhdpi"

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

    private val keyMissing =
        ProfileState.Content(
            profile = HOME,
            isActive = true,
            session = SessionState.Unreadable,
            sources = SourcesState.SignedOut,
            isKeyMissing = true,
        )

    @Test
    @Config(qualifiers = TALL_DAY)
    fun `signed in`() = capture("Profile_light", signedIn)

    @Test
    @DocumentationImage
    @Config(qualifiers = TALL_NIGHT)
    fun `signed in at night`() = capture("Profile_dark", signedIn)

    @Test
    @Config(qualifiers = PHONE)
    fun `blocked by the local network permission`() =
        capture("Profile_blocked_light", signedOut, failure(StackError.LocalNetworkBlocked))

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun `refused by the server`() =
        capture("Profile_denied_dark", signedOut, LoginState.Ended(HOME.id, LoginResult.Denied("access_denied")))

    @Test
    @Config(qualifiers = PHONE)
    fun `cannot read the login`() = capture("Profile_unreadable", signedIn.copy(session = SessionState.Unreadable))

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun `cannot read the login in German`() =
        capture("Profile_unreadable_german_dark", signedIn.copy(session = SessionState.Unreadable))

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun `does not find the key of the login`() = capture("Profile_key_missing_dark", keyMissing)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun `does not find the key of the login in German`() = capture("Profile_key_missing_german", keyMissing)

    @Test
    @Config(qualifiers = PHONE)
    fun `waits for the browser`() =
        capture("Profile_browser_light", signedOut, LoginState.Running(HOME.id, LoginStep.BROWSER))

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun `asks for the user name and the password`() =
        capture(
            "Profile_password",
            signedOut.copy(profile = HOME.copy(login = LoginMethod.Password)),
            LoginState.Ended(HOME.id, LoginResult.WrongCredentials),
        )

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun `asks for the token`() =
        capture("Profile_token_dark", signedOut.copy(profile = HOME.copy(login = LoginMethod.ServiceAccount)))

    @Test
    @Config(qualifiers = GERMAN + TALL_DAY)
    fun `cannot save a choice`() = capture("Profile_storage_german", signedIn.copy(problem = StackError.StorageFailed))

    @Test
    @Config(qualifiers = TALL_WIDE)
    fun wide() = capture("Profile_wide", signedIn)

    @Test
    @Config(qualifiers = TALL_DAY)
    fun `has permitted feeds`() =
        capture("Profile_feeds_light", signedIn.copy(profile = HOME.copy(feedHosts = setOf("blog.example.org"))))

    private fun failure(error: StackError) = LoginState.Ended(HOME.id, LoginResult.Failed(error))

    private fun capture(
        name: String,
        state: ProfileState,
        login: LoginState = LoginState.Idle,
    ) = picture(name) {
        ProfileScreen(
            state = state,
            login = login,
            refresh = REFRESH,
            onRefreshChange = {},
            onAction = {},
            onBack = {},
        )
    }

    private companion object {
        val REFRESH = BackgroundRefresh(isPossible = true, choices = ProfileOffline())
    }
}
