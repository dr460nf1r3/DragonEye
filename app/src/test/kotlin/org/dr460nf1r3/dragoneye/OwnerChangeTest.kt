package org.dr460nf1r3.dragoneye

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDestination
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.link.Link
import org.dr460nf1r3.dragoneye.link.toIntent
import org.dr460nf1r3.dragoneye.push.work.NotificationWork
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val TYPED = "Office network"
private val WORK = SAMPLE_PROFILE.copy(id = ProfileId("work"), name = "Work")
private val START = hasText("Dashboards") and isSelected()
private val NO_ALERTS = hasText("No Alertmanager")
private val FORM = hasSetTextAction() and hasText("Home")

/** The screens of one user or one company stay closed for the next one, in the real activity. */
@RunWith(RobolectricTestRunner::class)
class OwnerChangeTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app by lazy { RealScreens(compose) }
    private val profiles by lazy {
        EntryPointAccessors.fromApplication<NotificationWork>(compose.activity.application).profiles()
    }

    @Test
    fun `another active profile opens the start screen`() = opensTheStartBy { profiles.activate(WORK.id) }

    @Test
    fun `another Grafana opens the start screen`() =
        opensTheStartBy { home -> profiles.save(home.copy(grafanaUrl = "https://other.example.org")) }

    @Test
    fun `a deleted profile opens the start screen`() = opensTheStartBy { home -> profiles.delete(home.id) }

    @Test
    fun `another name of the profile and a login of another profile close no screen`() {
        val home = typeInForm()

        runBlocking {
            profiles.save(home.copy(name = "House"))
            profiles.save(WORK.copy(name = "Office"))
        }
        compose.waitForIdle()

        compose.onNode(hasText(TYPED, substring = true)).assertIsDisplayed()
    }

    @Test
    fun `a link of another profile leads back to the start screen only`() {
        typeInForm()

        app.touch(Link.Silences(WORK.id).toIntent(compose.activity))
        app.waitFor(NO_ALERTS, "the link does not open")
        assertEquals(WORK.id, runBlocking { profiles.active.first() }?.id)

        app.goBack()
        showsOnlyTheStart()
    }

    @Test
    fun `each link to alerts selects the profile of the alerts`() {
        app.addProfile()
        runBlocking { profiles.save(WORK) }
        val home = checkNotNull(runBlocking { profiles.active.first() })
        val alert = Fingerprint("00000000000000a1")
        val links =
            mapOf(
                Link.Group(WORK.id, mapOf("job" to "node")) to NO_ALERTS,
                Link.Group(WORK.id, emptyMap()) to NO_ALERTS,
                Link.Surface(SurfaceDestination.Alerts(WORK.id)) to NO_ALERTS,
                Link.Watch(PhoneTarget(WORK.id, alert = null)) to NO_ALERTS,
                Link.Watch(PhoneTarget(WORK.id, alert)) to hasText("Alert"),
            )

        links.forEach { (link, screen) ->
            app.touch(link.toIntent(compose.activity))

            app.waitFor(screen, "$link does not open the alerts")
            assertEquals("$link", WORK.id, runBlocking { profiles.active.first() }?.id)

            runBlocking { profiles.activate(home.id) }
            showsOnlyTheStart()
        }
    }

    private fun opensTheStartBy(event: suspend (Profile) -> Unit) {
        val home = typeInForm()

        runBlocking { event(home) }

        showsOnlyTheStart()
    }

    private fun typeInForm(): Profile {
        app.addProfile()
        runBlocking { profiles.save(WORK) }
        compose.onNodeWithContentDescription("Edit profile").performClick()
        app.waitFor(FORM, "the form does not open")
        compose.onNode(FORM).performTextInput(TYPED)
        return checkNotNull(runBlocking { profiles.active.first() })
    }

    private fun showsOnlyTheStart() {
        app.waitFor(START, "the start screen does not open")
        compose.onNode(hasText(TYPED, substring = true)).assertDoesNotExist()
        val hasScreenBelow = compose.runOnIdle { compose.activity.onBackPressedDispatcher.hasEnabledCallbacks() }
        assertEquals("back leaves the app", false, hasScreenBelow)
    }
}
