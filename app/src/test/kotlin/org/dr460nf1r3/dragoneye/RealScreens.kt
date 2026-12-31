package org.dr460nf1r3.dragoneye

import android.app.Instrumentation
import android.content.Intent
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.key
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.settings.login.Credentials
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginState
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginViewModel
import org.dr460nf1r3.dragoneye.link.LinkViewModel
import org.dr460nf1r3.dragoneye.push.work.NotificationWork
import org.dr460nf1r3.dragoneye.shell.AppShell
import org.dr460nf1r3.dragoneye.shell.ShellState
import org.dr460nf1r3.dragoneye.shell.ShellViewModel
import org.dr460nf1r3.dragoneye.shell.ShownContent
import org.dr460nf1r3.dragoneye.testing.screens.imageColors
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals

private val FORM = hasSetTextAction() and hasText("Grafana URL")
private val LOGIN = hasSetTextAction() and hasText("Service account token")
internal val SIGNED_OUT = hasText("The session has ended. Sign in again to see your data.")

/** Operates the screens of the app with the real object graph. */
internal class RealScreens(
    private val compose: AndroidComposeTestRule<*, MainActivity>,
) {
    val profiles by lazy {
        EntryPointAccessors.fromApplication<NotificationWork>(compose.activity.application).profiles()
    }

    /** What the screens of [show] tell the app. */
    val shown = ShownContent()

    /** Leaves the question of the update check with a no. */
    fun openForm() {
        waitFor(hasText("Get started"), "the first run does not welcome the user")
        compose.onNodeWithText("Get started").performScrollTo().performClick()
        waitFor(hasText("Look for updates?"), "the onboarding does not ask about updates")
        compose.onNodeWithText("Not now").performScrollTo().performClick()
        waitFor(FORM, "the onboarding does not end with the form")
    }

    fun addProfile() {
        openForm()
        compose.onNodeWithText("Token of a service account").performScrollTo().performClick()
        compose.onNode(hasSetTextAction() and hasText("Name")).performScrollTo().performTextInput("Home")
        compose.onNode(FORM).performScrollTo().performTextInput("https://grafana.example")
        compose.onNodeWithText("Save and sign in").performScrollTo().performClick()
        waitFor(LOGIN, "a new profile does not open the login")
    }

    /** Adds them without the form, and leaves the onboarding. The first one becomes the active one. */
    fun save(vararg added: Profile) {
        runBlocking { added.forEach { profiles.save(it) } }
        waitFor(hasText("Get started"), "the first run does not welcome the user")
        goBack()
    }

    /** Signs in without the screen of the login. */
    fun signIn(profile: Profile) {
        val login: LoginViewModel by compose.activity.viewModels()
        compose.runOnUiThread { login.signIn(profile, Credentials.ServiceAccountToken("a")) }
        compose.waitFor("the login to ${profile.name} does not end") { login.state.value is LoginState.Ended }
        assertEquals(LoginState.Ended(profile.id, LoginResult.SignedIn), login.state.value)
    }

    /** Call it on the screen of the login, which has the settings below it. */
    fun openUpdates(): SemanticsNodeInteraction {
        goBack()
        waitFor(hasText("Alerts on this phone"), "the login does not lead back to the settings")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Look for updates"))
        return compose.onNodeWithText("Look for updates")
    }

    fun signInFrom(screen: String) {
        waitFor(SIGNED_OUT, "$screen has no message about the login")
        compose.onNodeWithText("Sign in").performClick()
        waitFor(LOGIN, "$screen does not open the login")
    }

    fun waitFor(
        matcher: SemanticsMatcher,
        problem: String,
    ) = compose.waitFor(problem) {
        compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
    }

    fun goBack() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    /** The only profile, which the user added. */
    fun profile(): ProfileId = runBlocking { profiles.profiles.first() }.single().id

    /** Opens the link while the app runs. */
    fun touch(link: Intent) =
        compose.runOnUiThread { Instrumentation().callActivityOnNewIntent(compose.activity, link) }

    fun show(vararg screens: NavKey) {
        val login: LoginViewModel by compose.activity.viewModels()
        val shell: ShellViewModel by compose.activity.viewModels()
        val links: LinkViewModel by compose.activity.viewModels()
        compose.runOnUiThread {
            compose.activity.setContent {
                DragonEyeTheme(isMotionRemoved = true, colors = imageColors()) {
                    key(screens) {
                        AppShell(
                            state = ShellState.Ready(screens.toList()),
                            isMotionRemoved = true,
                            shown = shown,
                            screens = screensOf(login, shell, links),
                        ) { content -> content() }
                    }
                }
            }
        }
    }
}
