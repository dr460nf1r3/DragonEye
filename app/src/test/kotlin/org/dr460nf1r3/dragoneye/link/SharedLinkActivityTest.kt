package org.dr460nf1r3.dragoneye.link

import android.content.Intent
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.MainActivity
import org.dr460nf1r3.dragoneye.RealScreens
import org.dr460nf1r3.dragoneye.SIGNED_OUT
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val WORK = SAMPLE_PROFILE.copy(id = ProfileId("work"), name = "Work", grafanaUrl = "https://work.example")
private val GUEST = WORK.copy(id = ProfileId("guest"), name = "Guest")
private val NO_PROFILE = hasText("No profile for this link")
private val FORM = hasSetTextAction() and hasText("Grafana URL")

/** The way from the share sheet of Android to the screen, in the real activity. */
@RunWith(RobolectricTestRunner::class)
class SharedLinkActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app by lazy { RealScreens(compose) }
    private val profiles get() = app.profiles

    @Test
    fun `the chosen profile becomes active and opens the dashboard`() {
        app.save(SAMPLE_PROFILE, WORK, GUEST)

        share("https://work.example/d/nodes")
        app.waitFor(hasText("Choose a profile"), "the app does not ask for the profile")
        assertEquals(SAMPLE_PROFILE.id, active())
        compose.onNodeWithText("Guest").performClick()

        waitForScreenOf(GUEST)
        app.waitFor(SIGNED_OUT, "the dashboard does not open")
    }

    @Test
    fun `a panel of another profile opens, and back leads to its dashboard`() {
        app.save(SAMPLE_PROFILE, WORK)

        share("https://work.example/d/nodes?viewPanel=2")
        waitForScreenOf(WORK)
        app.waitFor(SIGNED_OUT, "the panel does not open")

        app.goBack()
        app.waitFor(SIGNED_OUT, "the dashboard is not below the panel")
        assertEquals(true, hasScreenBelow())
        app.goBack()
        assertEquals(false, hasScreenBelow())
    }

    @Test
    fun `an unknown server offers a new profile`() {
        app.save(SAMPLE_PROFILE)

        share("https://other.example/d/nodes")
        app.waitFor(NO_PROFILE, "the app does not say that no profile has the server")
        compose.onNodeWithText("Add profile").performClick()

        app.waitFor(FORM, "the form does not open")
    }

    @Test
    fun `an unknown server offers the first profile too`() {
        app.waitFor(hasText("Get started"), "the first run does not welcome the user")

        share("https://other.example/d/nodes")
        app.waitFor(NO_PROFILE, "the app does not say that no profile has the server")
        compose.onNodeWithText("Add profile").performClick()

        app.waitFor(FORM, "the form does not open")
    }

    private fun share(text: String) = app.touch(Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, text))

    // The list of the dashboards has the same message about the login, so the message does not prove a new screen.
    private fun waitForScreenOf(profile: Profile) =
        compose.waitFor("no screen of ${profile.name} opens") { active() == profile.id && hasScreenBelow() }

    private fun hasScreenBelow(): Boolean =
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.hasEnabledCallbacks() }

    private fun active(): ProfileId? = runBlocking { profiles.active.first() }?.id
}
