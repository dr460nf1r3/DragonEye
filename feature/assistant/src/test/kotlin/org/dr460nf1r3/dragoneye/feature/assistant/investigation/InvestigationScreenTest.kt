package org.dr460nf1r3.dragoneye.feature.assistant.investigation

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.notify.InvestigationProblem
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatActions
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatScreenState
import org.dr460nf1r3.dragoneye.feature.assistant.chat.NOW
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.press
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = PHONE)
class InvestigationScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val done = mutableListOf<String>()
    private val running = investigation(InvestigationState.Running(NOW))
    private val failed = investigation(InvestigationState.Failed(InvestigationProblem.KEY_REFUSED))
    private var page: InvestigationPage by mutableStateOf(shown())

    @Test
    fun `the name of the alert is no question of the user, and the verdict is at the top`() {
        show(shown(chat = answers(FIRST_ANSWER.copy(question = "Not from the user", texts = List(40) { "Line $it" }))))

        compose.onNodeWithText("Not from the user").assertDoesNotExist()
        compose.onNodeWithText(STEP_IN_REASON).assertIsDisplayed()
        compose.onNodeWithText("Ask about this alert").assertIsDisplayed()
    }

    @Test
    fun `a question closes the verdict, and a touch opens it again`() {
        show(shown())
        page = shown(chat = answers(FIRST_ANSWER, FOLLOW_UP))
        compose.settle()
        compose.onNodeWithText(STEP_IN_REASON).assertDoesNotExist()
        compose.onNodeWithText(FOLLOW_UP.question).assertIsDisplayed()

        compose.press("Step in · DiskFull")

        compose.onNodeWithText(STEP_IN_REASON).assertIsDisplayed()
    }

    @Test
    fun `a screen reader hears the start of the run and then the verdict`() {
        show(shown(running, NO_CHAT))
        assertNews("Investigating")

        page = shown()
        compose.settle()

        assertNews("Step in · $STEP_IN_REASON")
    }

    @Test
    fun `a failure asks the model about the alert, but not without a network`() {
        show(shown(failed, NO_CHAT.copy(isOffline = true)))
        compose.onNodeWithText("Ask for the cause").assertIsNotEnabled()

        page = shown(failed, NO_CHAT)
        compose.press("Ask for the cause")

        assertEquals(listOf("What is the cause of this alert?"), done)
    }

    @Test
    fun `a failure leads to the settings if the assistant is off`() {
        show(shown(failed, ChatScreenState()))

        compose.press("Open settings")

        assertEquals(listOf("settings"), done)
    }

    @Test
    fun `without the chat the first questions are below the verdict`() {
        show(shown(chat = NO_CHAT))

        compose.onNodeWithText(STEP_IN_REASON).assertIsDisplayed()
        compose.press("Which logs belong to this alert?")

        assertEquals(listOf("Which logs belong to this alert?"), done)
    }

    @Test
    fun `the alerts are of this profile, and the page has no icon of the assistant`() {
        show(shown())

        compose.onNodeWithText("1 alerts of home").assertIsDisplayed()
        compose.onNodeWithContentDescription("Assistant").assertDoesNotExist()
    }

    private fun assertNews(text: String) {
        val news = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        compose.onNode(news and hasContentDescription(text)).assertContentDescriptionEquals(text)
    }

    private fun show(first: InvestigationPage) {
        page = first
        val actions = ChatActions(onAsk = { done += it }, onSettings = { done += "settings" })
        val alerts = InvestigatedAlerts(rows = { profile, alerts -> Text("${alerts.size} alerts of ${profile.value}") })
        compose.setContent {
            Themed {
                AtTime(NOW) {
                    InvestigationScreen(
                        page = page,
                        draft = TextFieldState(),
                        actions = actions,
                        alerts = alerts,
                        onBack = {},
                    )
                }
            }
        }
        compose.settle()
    }
}
