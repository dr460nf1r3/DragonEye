package org.dr460nf1r3.dragoneye.assistant

import androidx.activity.viewModels
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.lifecycle.Lifecycle
import mockwebserver3.MockResponse
import org.dr460nf1r3.dragoneye.feature.settings.overview.SettingsViewModel
import org.dr460nf1r3.dragoneye.lock.AppLockViewModel
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val FIRST = "Which dashboards show the disks?"
private val EMPTY = hasText("What do you want to know?")

/** The chat in the real activity. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = PHONE)
class ChatInAppTest : LocalModelRules() {
    private val home by lazy { grafana.profile("Home") }
    private val lock: AppLockViewModel by lazy { compose.activity.viewModels<AppLockViewModel>().value }

    @Test
    fun `the icon is there as long as the profile has a model`() {
        signIn(home)
        compose.onNode(ICON).assertDoesNotExist()

        connectModel(home)
        compose.waitFor(ICON)

        click(hasText("Turn off for Home"))
        waitForEndOf(ICON, "the icon opens an assistant that is off")
    }

    @Test
    fun `a source opens its screen after the sheet is closed`() {
        signIn(home)
        connectModel(home)
        callBeforeAnswer(tool = "find_dashboards", arguments = """{"search":"disk"}""")
        ask(FIRST)

        click(hasText("Read 1 source"))
        click(hasText("disk"))

        compose.waitFor(hasSetTextAction() and hasText("disk"))
        waitForEndOf(QUESTION, "the sheet covers the screen that it opened")
        compose.onNode(hasContentDescription("Back")).assertIsDisplayed()
    }

    @Test
    fun `the lock hides the open chat until the unlock`() {
        signIn(home)
        connectModel(home)
        ask(FIRST)
        val settings by compose.activity.viewModels<SettingsViewModel>()
        compose.runOnUiThread { settings.setAppLock(true) }
        compose.waitFor("the lock does not turn on") { lock.enabled.value == true }

        val scenario = compose.activityRule.scenario
        listOf(Lifecycle.State.CREATED, Lifecycle.State.RESUMED).forEach(scenario::moveToState)

        compose.waitFor(hasText("DragonEye is locked"))
        listOf(QUESTION, hasText(ANSWER), hasText(FIRST)).forEach { compose.onNode(it).assertDoesNotExist() }
        compose.runOnUiThread { lock.unlock() }
        compose.waitFor(hasText(ANSWER))
    }

    @Test
    fun `another user gets an empty chat that works, also the first one after the second one`() {
        signIn(home)
        connectModel(home)
        ask(FIRST)

        listOf("robin", "kim").forEach { user ->
            grafana.answer("/api/user") { MockResponse(body = """{"login":"$user","name":"$user"}""") }
            app.signIn(home)
            waitForEndOf(QUESTION, "the chat stays open for $user")

            openChat()
            compose.waitFor(EMPTY)
            compose.onNode(hasText(FIRST)).assertDoesNotExist()
            click(hasContentDescription("Close"))
            waitForEndOf(QUESTION, "the chat does not close")
            ask(FIRST)
        }
    }
}
