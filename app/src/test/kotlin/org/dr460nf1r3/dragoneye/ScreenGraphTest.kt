package org.dr460nf1r3.dragoneye

import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.key
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.FullScreenPanelKey
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginViewModel
import org.dr460nf1r3.dragoneye.shell.AppShell
import org.dr460nf1r3.dragoneye.shell.ShellState
import org.dr460nf1r3.dragoneye.shell.ShellViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val FORM = hasSetTextAction() and hasText("Grafana URL")
private val LOGIN = hasSetTextAction() and hasText("Service account token")
private val SIGNED_OUT = hasText("The session has ended. Sign in again to see your data.")

/** Opens the screens of all features with the real object graph, so each view model is created with its real parts. */
@RunWith(RobolectricTestRunner::class)
class ScreenGraphTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `each screen of the dashboards leads to the login of the active profile`() {
        addProfile()
        waitFor(LOGIN, "a new profile does not open the login")

        repeat(2) { goBack() }
        signInFrom("the list of the dashboards")

        show(DashboardKey("node"))
        signInFrom("a dashboard")

        show(FullScreenPanelKey(uid = "node", panel = "1"))
        signInFrom("a panel")
    }

    @Test
    @Config(qualifiers = "w900dp-h800dp")
    fun `two dashboards can link to each other`() {
        val stack = listOf(DashboardListKey, DashboardKey("a"), DashboardKey("b"), DashboardKey("a"))
        show(*stack.toTypedArray())

        repeat(stack.size - 1) {
            compose.waitForIdle()
            goBack()
        }

        waitFor(hasText("No profile"), "the way back does not end at the list")
    }

    private fun addProfile() {
        waitFor(FORM, "the first run does not open the form")
        compose.onNodeWithText("Token of a service account").performScrollTo().performClick()
        compose.onNode(hasSetTextAction() and hasText("Name")).performScrollTo().performTextInput("Home")
        compose.onNode(FORM).performScrollTo().performTextInput("https://grafana.example")
        compose.onNodeWithText("Save and sign in").performScrollTo().performClick()
    }

    private fun signInFrom(screen: String) {
        waitFor(SIGNED_OUT, "$screen has no message about the login")
        compose.onNodeWithText("Sign in").performClick()
        waitFor(LOGIN, "$screen does not open the login")
    }

    private fun waitFor(
        matcher: SemanticsMatcher,
        problem: String,
    ) = compose.waitUntil(conditionDescription = problem, timeoutMillis = 10_000) {
        compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
    }

    private fun goBack() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    private fun show(vararg screens: NavKey) {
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
