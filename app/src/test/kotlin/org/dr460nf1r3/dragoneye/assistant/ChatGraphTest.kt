package org.dr460nf1r3.dragoneye.assistant

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import org.dr460nf1r3.dragoneye.ALERTMANAGER
import org.dr460nf1r3.dragoneye.SILENCE
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.push.work.NotificationWork
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.press
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

private val WEB_TEAM = listOf(LabelMatcher(name = "team", value = "web"))

/** The writes of the chat with the real object graph. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = PHONE)
class ChatGraphTest : LocalModelRules() {
    private val application by lazy { compose.activity.application }
    private val work by lazy { EntryPointAccessors.fromApplication<NotificationWork>(application) }

    @Test
    fun `a confirmed change of the matchers registers the phone again after the end of the screen`() {
        val home = grafana.profile("Home").copy(relayUrl = grafana.otherUrl)
        signIn(home)
        connectModel(home)
        compose.press("Suggest changes")
        callBeforeAnswer(tool = "suggest_notification_rule", arguments = """{"matchers":["team=\"web\""]}""")
        val save = hasText("Save notifications")
        ask("Tell me only about the alerts of the web team.", answer = save)
        forgetProblemOf(home)

        click(save)
        compose.activityRule.scenario.close()

        compose.waitFor("the confirmed change is not saved") { stateOf(home).matchers == WEB_TEAM }
        compose.waitFor("the phone does not register again") { stateOf(home).problem != null }
    }

    @Test
    fun `the alert list behind the chat loads again at once after the end of a silence`() {
        val isEnded = AtomicBoolean()
        val loads = AtomicInteger()
        grafana.answer("$ALERTMANAGER/alerts") { MockResponse(body = "[]") }
        grafana.answer("$ALERTMANAGER/silences") {
            if (isEnded.get()) loads.incrementAndGet()
            MockResponse(body = "[$SILENCE]")
        }
        grafana.answer("$ALERTMANAGER/silence/disk") {
            isEnded.set(true)
            MockResponse()
        }
        val home = grafana.profile("Home").copy(alertmanagerUid = "am")
        signIn(home)
        connectModel(home)
        compose.press("Suggest changes")
        repeat(2) { app.goBack() }
        click(hasText("Alerts") and hasClickAction())
        compose.waitFor(hasText("No alerts"))
        callBeforeAnswer(tool = "suggest_silence", arguments = """{"kind":"END","id":"disk"}""")
        val end = hasText("End silence")
        ask("End the silence of the disk.", answer = end)

        click(end)

        compose.waitFor("the list does not load the silences again") { loads.get() > 0 }
    }

    // The relay has no token, so each registration ends with a problem. A new problem thus shows a new registration.
    private fun forgetProblemOf(profile: Profile) =
        runBlocking {
            work.registrar().sync()
            assertNotNull(stateOf(profile).problem)
            work.store().updateState(profile.id) { it.copy(problem = null) }
        }

    private fun stateOf(profile: Profile) = runBlocking { work.store().state(profile.id).first() }
}
