package org.dr460nf1r3.dragoneye.lock

import android.content.Intent
import androidx.activity.viewModels
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.test.core.app.ActivityScenario
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.MainActivity
import org.dr460nf1r3.dragoneye.RealScreens
import org.dr460nf1r3.dragoneye.SIGNED_OUT
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDestination
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.feature.settings.overview.SettingsViewModel
import org.dr460nf1r3.dragoneye.link.Link
import org.dr460nf1r3.dragoneye.link.staticShortcuts
import org.dr460nf1r3.dragoneye.link.toIntent
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow

private val LOCKED = hasText("DragonEye is locked")
private val NO_ALERTMANAGER = hasText("No Alertmanager")
private val ALERTS = hasText("Alerts") and isSelected()
private val LOCK_SCREEN =
    listOf("DragonEye is locked", "Your dashboards are hidden until you unlock the app.", "Unlock")

/** The lock in the real activity with the real screens. */
@RunWith(RobolectricTestRunner::class)
class LockedActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app by lazy { RealScreens(compose) }
    private val lock: AppLockViewModel by lazy { viewModelOfActivity() }

    @Test
    fun `leaving the app hides each screen until the user unlocks it`() {
        app.addProfile()
        turnOn()

        leaveAndReturn()

        app.waitFor(LOCKED, "the app does not lock")
        assertEquals(LOCK_SCREEN, texts())
        unlock()
        app.waitFor(hasText("Service account token"), "the screen from before does not come back")
    }

    @Test
    fun `each link opens its screen only after the unlock`() {
        app.addProfile()
        turnOn()

        linksOf(app.profile()).forEach { (screen, link) ->
            leaveAndReturn()
            app.waitFor(LOCKED, "the app does not lock")
            app.touch(link.toIntent(compose.activity))
            showsOnlyTheLock(link)
            unlock()
            app.waitFor(screen, "$link does not open")
        }
    }

    @Test
    fun `a shared text shows its answer only after the unlock`() {
        app.addProfile()
        turnOn()

        mapOf(
            "https://grafana.example/d/nodes" to SIGNED_OUT,
            "https://other.example/d/nodes" to hasText("No profile for this link"),
        ).forEach { (text, screen) ->
            leaveAndReturn()
            app.waitFor(LOCKED, "the app does not lock")
            share(text)
            showsOnlyTheLock(text)
            unlock()
            app.waitFor(screen, "$text does not open")
        }
    }

    @Test
    fun `the lock also hides the sheet of a shared text`() {
        app.addProfile()
        turnOn()
        val sheet = hasText("No profile for this link")
        share("https://other.example/d/nodes")
        app.waitFor(sheet, "the sheet does not open")

        leaveAndReturn()

        app.waitFor(LOCKED, "the app does not lock")
        showsOnlyTheLock("the sheet")
        unlock()
        app.waitFor(sheet, "the sheet does not come back")
    }

    @Test
    fun `each static shortcut opens its screen only after the unlock`() {
        val shortcuts = compose.activity.staticShortcuts()
        assertEquals(2, shortcuts.size)
        app.addProfile()
        turnOn()

        shortcuts.zip(listOf(ALERTS, hasText("New silence"))).forEach { (shortcut, screen) ->
            assertEquals(compose.activity.componentName, shortcut.component)
            leaveAndReturn()
            app.waitFor(LOCKED, "the app does not lock")
            app.touch(shortcut)
            showsOnlyTheLock(shortcut)
            unlock()
            app.waitFor(screen, "$shortcut does not open")
        }
    }

    @Test
    fun `a link that starts the app waits for the unlock`() {
        app.addProfile()
        turnOn()
        val link = Link.Group(app.profile(), mapOf("job" to "node")).toIntent(compose.activity)
        compose.activityRule.scenario.close()

        ActivityScenario.launch<MainActivity>(link).use { started ->
            app.waitFor(LOCKED, "the app starts without the lock")
            showsOnlyTheLock(link)
            started.onActivity { activity ->
                activity
                    .viewModels<AppLockViewModel>()
                    .value
                    .unlock()
            }
            app.waitFor(NO_ALERTMANAGER, "the alerts do not open")
        }
    }

    @Test
    fun `only the open app can show the prompt of a confirmation`() {
        app.addProfile()
        turnOn()
        assertNotEquals(UnlockResult.NoPrompt, answerOfPrompt())

        leaveAndReturn()
        app.waitFor(LOCKED, "the app does not lock")

        assertEquals(UnlockResult.NoPrompt, answerOfPrompt())
    }

    @Test
    @Config(shadows = [RecentsPicture::class])
    fun `the recent apps show no picture of an app with a lock`() {
        val picture = Shadow.extract<RecentsPicture>(compose.activity)
        compose.waitFor("an app without a lock has no picture") { picture.isShown == true }

        turnOn()

        compose.waitFor("an app with a lock has a picture") { picture.isShown == false }
    }

    private fun linksOf(profile: ProfileId): List<Pair<SemanticsMatcher, Link>> =
        listOf(
            NO_ALERTMANAGER to Link.Group(profile, mapOf("job" to "node")),
            hasText("Service account token") to Link.Problem(profile),
            hasText("Silences") to Link.Silences(profile),
            ALERTS to Link.Surface(SurfaceDestination.Alerts(profile)),
            SIGNED_OUT to Link.Surface(SurfaceDestination.Dashboard(profile, "nodes")),
            hasText("New silence") to Link.Surface(SurfaceDestination.NewSilence),
            ALERTS to Link.Watch(PhoneTarget(profile, alert = null)),
            hasText("Alert") to Link.Watch(PhoneTarget(profile, Fingerprint("00000000000000a1"))),
        )

    private fun showsOnlyTheLock(link: Any) {
        compose.waitForIdle()
        assertEquals("$link", LOCK_SCREEN, texts())
    }

    // Null if a prompt is open, because nobody answers it here.
    private fun answerOfPrompt(): UnlockResult? =
        runBlocking { withTimeoutOrNull(500) { compose.activity.unlock.request() } }

    private fun turnOn() {
        val settings: SettingsViewModel = viewModelOfActivity()
        compose.runOnUiThread { settings.setAppLock(true) }
        compose.waitFor("the lock does not turn on") { lock.enabled.value == true }
    }

    private fun leaveAndReturn() {
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
    }

    private fun share(text: String) = app.touch(Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, text))

    private fun unlock() = compose.runOnUiThread { lock.unlock() }

    private inline fun <reified T : ViewModel> viewModelOfActivity(): T = compose.activity.viewModels<T>().value

    private fun texts(): List<String> {
        val nodes =
            generateSequence(listOf(compose.onRoot(useUnmergedTree = true).fetchSemanticsNode())) { level ->
                level.flatMap { it.children }.ifEmpty { null }
            }
        return nodes
            .flatten()
            .flatMap { it.config.getOrElseNullable(SemanticsProperties.Text) { null }.orEmpty() }
            .map { it.text }
            .toList()
    }
}
