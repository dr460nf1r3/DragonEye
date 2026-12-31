package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.feature.alerts.ALERTS
import org.dr460nf1r3.dragoneye.feature.alerts.AlertBench
import org.dr460nf1r3.dragoneye.feature.alerts.NOW
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.alert
import org.dr460nf1r3.dragoneye.feature.alerts.keptAlerts
import org.dr460nf1r3.dragoneye.feature.alerts.listState
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.alerts.show
import org.dr460nf1r3.dragoneye.feature.alerts.silence
import org.dr460nf1r3.dragoneye.feature.alerts.silencedBy
import org.dr460nf1r3.dragoneye.feature.alerts.undo
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.ZoneOffset

private const val WEB = "web-1 does not answer"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1200dp")
class AlertListScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var bench = AlertBench(alert(instance = "web-1"), alert(instance = "web-2"))
    private val opened = mutableListOf<Fingerprint>()
    private val edited = mutableListOf<Fingerprint>()
    private val histories = mutableListOf<Fingerprint?>()
    private val menu = mutableListOf<String>()
    private val haptics = FeltHaptics()
    private var backs = 0
    private var signIns = 0
    private var silenceLists = 0

    @Test
    fun `a swipe acknowledges one alert, the row stays and the undo expires the silence`() {
        show()
        compose.onNodeWithText(WEB).performTouchInput { swipeRight() }
        compose.settle()

        val matchers =
            bench.silences.saved
                .single()
                .matchers
        assertTrue(matchers.contains(LabelMatcher(name = "instance", value = "web-1")))
        compose.onNodeWithText(WEB).assertIsDisplayed()
        compose.onNodeWithText("1 alert acknowledged until", substring = true).assertIsDisplayed()
        assertEquals(HapticFeedbackType.Confirm, haptics.felt.first())

        compose.undo(bench)
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun `TalkBack has an action for each swipe`() {
        show()
        compose.onNodeWithText(WEB).performCustomAccessibilityActionWithLabel("Acknowledge")
        compose.settle()
        assertEquals(1, bench.silences.saved.size)

        compose.onNodeWithText(WEB).performCustomAccessibilityActionWithLabel("Silence")
        compose.settle()
        compose.onNodeWithText("Silence 1 alert").assertIsDisplayed()
    }

    @Test
    fun `a silenced alert says who did it and has no second acknowledgement`() {
        bench.source.alerts.replaceAll { it.silencedBy(silence()) }
        bench.silences.silences += silence()
        bench.source.alerts.removeAt(1)
        show()
        compose.onNodeWithText("Acknowledged by Kim until", substring = true).performTouchInput { swipeRight() }
        compose.settle()

        assertEquals(0, bench.silences.saved.size)
        val labels =
            compose
                .onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions).and(hasText(WEB)))
                .fetchSemanticsNode()
                .config[SemanticsActions.CustomActions]
                .map { it.label }
        assertEquals(listOf("Silence"), labels)
        compose.onNodeWithText("No active alerts").assertIsDisplayed()
    }

    @Test
    fun `an old list with only silenced alerts does not speak of now`() {
        val state = listState(keptAlerts(listOf(ALERTS[1])))
        compose.setContent {
            Themed {
                AtTime(NOW) {
                    AlertListScreen(
                        state = state,
                        running = ActionState(),
                        actions = AlertListActions(),
                        zone = ZoneOffset.UTC,
                    )
                }
            }
        }

        compose.onNodeWithText("No active alerts at", substring = true).assertIsDisplayed()
        compose.onNodeWithText("All alerts are silenced or inhibited.").assertDoesNotExist()
    }

    @Test
    fun `the heading acknowledges the whole group`() {
        show()
        compose.onNodeWithContentDescription("Acknowledge 2 alerts of InstanceDown").performClick()
        compose.settle()

        compose.onNodeWithText("2 alerts acknowledged until", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a swipe to the other side silences with a period and a comment`() {
        show()
        compose.onNodeWithText(WEB).performTouchInput { swipeLeft() }
        compose.settle()
        compose.onNodeWithText("4 hours").performClick().assertIsOn()
        compose.onNode(hasSetTextAction()).performTextInput("New disk")
        compose.onNodeWithText("Silence until", substring = true).performScrollTo().performClick()
        compose.settle()

        val draft = bench.silences.saved.single()
        assertEquals(NOW + Duration.ofHours(4), draft.end)
        assertEquals("New disk", draft.comment)
        compose.onNodeWithText("1 alert silenced until", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the sheet opens the complete form for one alert`() {
        show()
        compose.onNodeWithText(WEB).performTouchInput { swipeLeft() }
        compose.settle()
        compose.onNodeWithText("Edit all fields").performScrollTo().performClick()
        compose.settle()

        assertEquals(listOf(alert().fingerprint), edited)
    }

    @Test
    fun `many alerts need a second confirmation`() {
        repeat(10) { bench.source.alerts += alert(instance = "node-$it") }
        show()
        compose.onNodeWithContentDescription("Acknowledge 12 alerts of InstanceDown").performClick()
        compose.settle()
        assertEquals(0, bench.silences.saved.size)

        compose.onNodeWithText("Silence 12 alerts?").assertIsDisplayed()
        compose.onNodeWithText("Silence").performClick()
        compose.settle()
        compose.onNodeWithText("12 alerts acknowledged until", substring = true).assertIsDisplayed()
    }

    @Test
    fun `without a connection nothing changes and the user can try again`() {
        show()
        bench.source.error = StackError.Unreachable
        compose.onNodeWithText(WEB).performTouchInput { swipeRight() }
        compose.settle()
        val refusal = "Not acknowledged. Server not reachable. Nothing was changed."
        compose.onNodeWithText(refusal, substring = true).assertIsDisplayed()

        bench.source.error = null
        compose.onNodeWithText("Try again").performClick()
        compose.settle()
        assertEquals(1, bench.silences.saved.size)
    }

    @Test
    fun `a lost answer does not say that nothing changed, and one tap does not repeat the write`() {
        bench.silences.areAnswersLost = true
        show()
        compose.onNodeWithContentDescription("Acknowledge 2 alerts of InstanceDown").performClick()
        compose.settle()

        val text = "No answer. The change may be saved or not. Check the current state before you repeat it."
        compose.onNodeWithText(text).assertIsDisplayed()
        compose.onNodeWithText("Try again").assertDoesNotExist()
        assertEquals(1, bench.silences.saved.size)
    }

    @Test
    fun `a Viewer reads why nothing is acknowledged`() {
        show()
        bench.silences.error = StackError.Forbidden(reason = null)
        compose.onNodeWithText(WEB).performTouchInput { swipeRight() }
        compose.settle()

        compose.onNodeWithText("Your account does not have the role for this", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Undo").assertDoesNotExist()
        assertEquals(listOf(HapticFeedbackType.Reject), haptics.felt)
    }

    @Test
    fun `the silences and the history are one tap away, also without an Alertmanager and a relay`() {
        bench = AlertBench(profile = SAMPLE_PROFILE.copy(alertmanagerUid = null, relayUrl = null))
        show()
        compose.onNodeWithContentDescription("Silences").performClick()
        compose.onNodeWithContentDescription("Alert history").performClick()

        assertEquals(1, silenceLists)
        assertEquals(listOf<Fingerprint?>(null), histories)
    }

    @Test
    fun `an ended session leads to the login`() {
        show()
        bench.silences.error = StackError.SignedOut
        compose.onNodeWithText(WEB).performTouchInput { swipeRight() }
        compose.settle()
        compose.onNodeWithText("Sign in").performClick()
        compose.settle()

        assertEquals(1, signIns)
    }

    @Test
    fun `a tap on a severity and a label filter hide alerts, and one button shows all again`() {
        bench.source.alerts += alert(name = "DiskFull", instance = "db-1", severity = "warning")
        show()
        compose.onNode(isToggleable().and(hasText("Warning"))).performClick()
        compose.settle()
        compose.onNodeWithText(WEB).assertDoesNotExist()

        compose.onNodeWithContentDescription("Grouping and filters").performClick()
        compose.settle()
        compose.onNode(hasSetTextAction()).performTextInput("instance=web-1")
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.settle()
        compose.onNodeWithText("No match").assertExists()
        compose.onAllNodesWithText("Clear filters").onLast().performClick()
        compose.settle()
        compose.onNodeWithText(WEB).assertExists()
    }

    @Test
    fun `a tap opens the alert`() {
        show()
        compose.onNodeWithText(WEB).performClick()

        assertEquals(listOf(alert().fingerprint), opened)
    }

    @Test
    fun `the alerts of a rule have its filter, which the user can remove, and a way back`() {
        bench.source.alerts += alert(name = "DiskFull", instance = "db-1", severity = "warning")
        val matcher = LabelMatcher(name = "alertname", value = "DiskFull")
        show(AlertListKey(listOf(matcher)))
        compose.onNodeWithText(WEB).assertDoesNotExist()

        compose.onNodeWithContentDescription("Remove the filter $matcher").performClick()
        compose.settle()
        compose.onNodeWithText(WEB).assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun `the menu leads to the stack health and the settings, and the list of the bar has no way back`() {
        show()
        compose.onNodeWithContentDescription("Back").assertDoesNotExist()
        listOf("Stack health", "Settings").forEach { entry ->
            compose.onNodeWithContentDescription("More").performClick()
            compose.onNodeWithText(entry).performClick()
            compose.settle()
        }

        assertEquals(listOf("health", "settings"), menu)
    }

    private fun show(key: AlertListKey = AlertListKey()) {
        val viewModel = bench.list(matchers = key.matchers)
        compose.show(haptics) {
            AlertListRoute(
                key = key,
                onBack = { backs++ },
                links =
                    AlertLinks(
                        common =
                            CommonLinks(
                                onOpenSettings = { menu += "settings" },
                                onOpenStackHealth = { menu += "health" },
                            ),
                        onOpenAlert = { _, alert -> opened += alert },
                        onOpenProfile = { signIns++ },
                        onOpenSilences = { silenceLists++ },
                        onEditNewSilence = { _, alert -> edited += alert },
                        onOpenHistory = { histories += it },
                    ),
                viewModel = viewModel,
            )
        }
    }
}
