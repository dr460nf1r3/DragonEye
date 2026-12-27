package org.dr460nf1r3.dragoneye

import android.app.Instrumentation
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.key
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginViewModel
import org.dr460nf1r3.dragoneye.push.NotificationTarget
import org.dr460nf1r3.dragoneye.push.toIntent
import org.dr460nf1r3.dragoneye.push.work.NotificationWork
import org.dr460nf1r3.dragoneye.shell.AppShell
import org.dr460nf1r3.dragoneye.shell.ShellState
import org.dr460nf1r3.dragoneye.shell.ShellViewModel

private val FORM = hasSetTextAction() and hasText("Grafana URL")
private val LOGIN = hasSetTextAction() and hasText("Service account token")
internal val SIGNED_OUT = hasText("The session has ended. Sign in again to see your data.")

/** Operates the screens of the app with the real object graph. */
internal class RealScreens(
    private val compose: AndroidComposeTestRule<*, MainActivity>,
) {
    fun addProfile() {
        waitFor(FORM, "the first run does not open the form")
        compose.onNodeWithText("Token of a service account").performScrollTo().performClick()
        compose.onNode(hasSetTextAction() and hasText("Name")).performScrollTo().performTextInput("Home")
        compose.onNode(FORM).performScrollTo().performTextInput("https://grafana.example")
        compose.onNodeWithText("Save and sign in").performScrollTo().performClick()
        waitFor(LOGIN, "a new profile does not open the login")
    }

    fun signInFrom(screen: String) {
        waitFor(SIGNED_OUT, "$screen has no message about the login")
        compose.onNodeWithText("Sign in").performClick()
        waitFor(LOGIN, "$screen does not open the login")
    }

    fun waitFor(
        matcher: SemanticsMatcher,
        problem: String,
    ) = compose.waitUntil(conditionDescription = problem, timeoutMillis = 10_000) {
        compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
    }

    fun goBack() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    /** Opens the alerts of the only profile, as a notification of a group with one label does. */
    fun touchNotification() {
        val work = EntryPointAccessors.fromApplication<NotificationWork>(compose.activity.application)
        val profile = runBlocking { work.profiles().profiles.first() }.single()
        val link = NotificationTarget(profile.id, mapOf("job" to "node")).toIntent(compose.activity)
        compose.runOnUiThread { Instrumentation().callActivityOnNewIntent(compose.activity, link) }
    }

    fun show(vararg screens: NavKey) {
        val login: LoginViewModel by compose.activity.viewModels()
        val shell: ShellViewModel by compose.activity.viewModels()
        compose.runOnUiThread {
            compose.activity.setContent {
                DragonEyeTheme(isMotionRemoved = true) {
                    key(screens) {
                        AppShell(
                            state = ShellState.Ready(screens.toList()),
                            isMotionRemoved = true,
                            screens = screensOf(login, shell),
                        ) { content -> content() }
                    }
                }
            }
        }
    }
}
