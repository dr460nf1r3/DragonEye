package org.dr460nf1r3.dragoneye.lock

import androidx.activity.viewModels
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.MainActivity
import org.dr460nf1r3.dragoneye.RealScreens
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.feature.settings.overview.SettingsViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow

private val LOCKED = hasText("DragonEye is locked")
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
    fun `a notification opens its screen only after the unlock`() {
        app.addProfile()
        turnOn()
        leaveAndReturn()
        app.waitFor(LOCKED, "the app does not lock")

        app.touchNotification()

        compose.waitForIdle()
        assertEquals(LOCK_SCREEN, texts())
        unlock()
        app.waitFor(hasText("No Alertmanager"), "the alerts do not open")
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
        waitUntil("an app without a lock has no picture") { picture.isShown == true }

        turnOn()

        waitUntil("an app with a lock has a picture") { picture.isShown == false }
    }

    // Null if a prompt is open, because nobody answers it here.
    private fun answerOfPrompt(): UnlockResult? {
        val request = CoroutineScope(Dispatchers.Main.immediate).async { compose.activity.unlock.request() }
        compose.waitForIdle()
        return if (request.isCompleted) runBlocking { request.await() } else null.also { request.cancel() }
    }

    private fun turnOn() {
        val settings: SettingsViewModel = viewModelOfActivity()
        compose.runOnUiThread { settings.setAppLock(true) }
        waitUntil("the lock does not turn on") { lock.enabled.value == true }
    }

    // A condition that does not look at the screen does not let the main thread run.
    private fun waitUntil(
        problem: String,
        condition: () -> Boolean,
    ) = compose.waitUntil(problem, 10_000) {
        compose.waitForIdle()
        condition()
    }

    private fun leaveAndReturn() {
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
    }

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
