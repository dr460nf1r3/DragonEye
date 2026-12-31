package org.dr460nf1r3.dragoneye.link

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import org.dr460nf1r3.dragoneye.MainActivity
import org.dr460nf1r3.dragoneye.RealScreens
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDestination
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val WELCOME = hasText("Get started")

/**
 * Touches outside of the app while it has no profile, in the real activity. A notification and a widget can stay after
 * the user has deleted the last profile.
 */
@RunWith(RobolectricTestRunner::class)
class OnboardingLinksTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app by lazy { RealScreens(compose) }
    private val deleted = ProfileId("deleted")

    private val links =
        listOf(
            Link.Surface(SurfaceDestination.Alerts(null)),
            Link.Surface(SurfaceDestination.Alerts(deleted)),
            Link.Surface(SurfaceDestination.NewSilence),
            Link.Surface(SurfaceDestination.Dashboard(deleted, uid = "nodes")),
            Link.Surface(SurfaceDestination.PanelPage(deleted, uid = "nodes", panel = PanelKey("7"))),
            Link.Group(deleted, mapOf("job" to "node")),
            Link.Silences(deleted),
            Link.Problem(deleted),
        )

    @Test
    fun `no link and no static shortcut skips the onboarding`() {
        app.waitFor(WELCOME, "the first run does not welcome the user")

        links.map { it.toIntent(compose.activity) }.plus(compose.activity.staticShortcuts()).forEach { link ->
            app.touch(link)
            compose.waitForIdle()
            compose.onNode(WELCOME).assertIsDisplayed()
        }
    }

    @Test
    fun `a link that starts the app without a profile opens the onboarding`() {
        val link = Link.Group(deleted, mapOf("job" to "node")).toIntent(compose.activity)
        compose.activityRule.scenario.close()

        ActivityScenario.launch<MainActivity>(link).use {
            app.waitFor(WELCOME, "the app does not start with the onboarding")
            compose.waitForIdle()
            compose.onNode(WELCOME).assertIsDisplayed()
        }
    }

    @Test
    fun `a link keeps the text of the first profile`() {
        app.openForm()
        val name = hasSetTextAction() and hasText("Name")
        compose.onNode(name).performScrollTo().performTextInput("Home")

        links.forEach { app.touch(it.toIntent(compose.activity)) }
        compose.waitForIdle()

        compose.onNode(hasSetTextAction() and hasText("Home")).assertIsDisplayed()
    }
}
