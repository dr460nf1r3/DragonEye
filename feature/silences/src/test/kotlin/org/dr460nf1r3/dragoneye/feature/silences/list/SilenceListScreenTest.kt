package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.alerts.template.with
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.silences.DISK
import org.dr460nf1r3.dragoneye.feature.silences.EXPIRED
import org.dr460nf1r3.dragoneye.feature.silences.NOW
import org.dr460nf1r3.dragoneye.feature.silences.PROFILE
import org.dr460nf1r3.dragoneye.feature.silences.REBOOT
import org.dr460nf1r3.dragoneye.feature.silences.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.silences.alert
import org.dr460nf1r3.dragoneye.feature.silences.silence
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.ZoneOffset

private const val REFUSED = "Not permitted. Nothing was changed. Your account does not have the role for this."

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class SilenceListScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var screens = ScreenEnvironment()
    private val opened = mutableListOf<String>()
    private val saved = mutableListOf<SilenceTemplate>()
    private val haptics = FeltHaptics()
    private var signIns = 0

    @Test
    fun `only an acknowledgement has the mark`() {
        screens.silences.silences += listOf(silence("one", comment = "ACK! I look at it"), silence("two"))
        show()

        compose.onAllNodesWithText("Acknowledgement").assertCountEquals(1)
        text("ACK! I look at it").assertIsDisplayed()
    }

    @Test
    fun `a silence ends with one tap and comes back with undo`() {
        screens.silences.silences += silence("one")
        show()

        text("End now").performClick()
        text("Expired").assertIsDisplayed()
        assertEquals(listOf(HapticFeedbackType.Confirm), haptics.felt)
        text("Undo").performClick()

        text("Active").assertIsDisplayed()
        assertEquals(1, screens.silences.silences.count { it.state == SilenceState.ACTIVE })
    }

    @Test
    fun `an old list without silences does not speak of now`() {
        val state = SilenceListState.Content(emptyList(), DataTime(NOW - Duration.ofHours(4), isOutdated = true))
        compose.setContent {
            Themed { AtTime(NOW) { SilenceListScreen(state, ZoneOffset.UTC, SilenceListActions()) } }
        }

        compose.onNodeWithText("No silences at", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Alertmanager sends the notifications of all alerts.").assertDoesNotExist()
    }

    @Test
    fun `an extension over many alerts asks first`() {
        screens.silences.silences += silence("one")
        screens.source.alerts += List(12) { alert("DiskFull", instance = "node-$it") }
        show()

        text("Extend").performClick()
        text("4 hours").performClick()
        text("Silence 12 alerts?").assertIsDisplayed()
        text("Silence").performClick()

        compose.onNode(hasText("Silenced until", substring = true)).assertIsDisplayed()
        assertEquals(1, screens.silences.saved.size)
    }

    @Test
    fun `a viewer sees why nothing changed`() {
        screens.silences.silences += silence("one")
        show()
        screens.silences.error = StackError.Forbidden(null)

        text("End now").performClick()

        text("Not ended. $REFUSED").assertIsDisplayed()
        text("Try again").assertDoesNotExist()
        text("End now").assertIsDisplayed()
        assertEquals(listOf(HapticFeedbackType.Reject), haptics.felt)
    }

    @Test
    fun `without a network nothing ends, and one tap tries it again`() {
        screens.silences.silences += silence("one")
        show()
        screens.silences.error = StackError.NoNetwork(NetworkState.NONE)
        text("End now").performClick()
        compose.onNodeWithText("Not ended.", substring = true).assertIsDisplayed()

        screens.silences.error = null
        text("Try again").performClick()
        text("Expired").assertIsDisplayed()
    }

    @Test
    fun `a viewer sees why nothing is extended`() = assertRefused(silence("one"), action = "Extend")

    @Test
    fun `a viewer sees why nothing starts again`() = assertRefused(EXPIRED, action = "Silence again")

    @Test
    fun `an expired silence can start again but not end`() {
        screens.silences.silences += EXPIRED
        show()

        compose.onNodeWithText("End now").assertDoesNotExist()
        text("Silence again").performClick()
        text("1 hour").performClick()

        text("Active").assertIsDisplayed()
    }

    @Test
    fun `a tap on a silence opens it, and the button opens an empty form`() {
        screens.silences.silences += silence("one")
        show()

        text("Maintenance one").performClick()
        compose.onNodeWithContentDescription("New silence").performClick()

        assertEquals(listOf("one", "new"), opened)
    }

    @Test
    fun `the last silence of a long list can be reached`() {
        screens.silences.silences += List(12) { silence("$it") } + EXPIRED
        show()

        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Maintenance old"))

        text("Silence again").assertIsDisplayed()
    }

    @Test
    fun `an ended session offers the login`() {
        screens.silences.error = StackError.SignedOut
        show()

        text("Sign in").performClick()

        assertEquals(1, signIns)
    }

    @Test
    fun `a profile without an Alertmanager leads to the settings`() {
        screens = ScreenEnvironment(profiles = FakeProfileStore(PROFILE.copy(alertmanagerUid = null)))
        show()

        text("No Alertmanager").assertIsDisplayed()
        text("Open settings").performClick()

        assertEquals(listOf("settings"), opened)
    }

    @Test
    fun `a new silence has no question without a template`() {
        show()

        compose.onNodeWithContentDescription("New silence").performClick()

        assertEquals(listOf("new"), opened)
    }

    @Test
    fun `a new silence offers the templates and the empty form`() {
        runBlocking { screens.templates.update(PROFILE.id) { it.with(REBOOT) } }
        show()

        compose.onNodeWithContentDescription("New silence").performClick()
        text("30 minutes · instance = web-1").performClick()
        compose.onNodeWithContentDescription("New silence").performClick()
        text("Empty silence").performClick()

        assertEquals(listOf("Reboot web-1", "new"), opened)
        text("Empty silence").assertDoesNotExist()
    }

    @Test
    fun `a silence of the list becomes a template with its duration`() {
        screens.silences.silences += silence("one")
        show()

        compose.onNodeWithContentDescription("More").performClick()
        text("Save as template").performClick()

        val expected = SilenceTemplate(name = "", matchers = listOf(DISK), minutes = 120, comment = "Maintenance one")
        assertEquals(listOf(expected), saved)
        assertEquals(emptyList<String>(), opened)
    }

    private fun assertRefused(
        silence: Silence,
        action: String,
    ) {
        screens.silences.silences += silence
        show()
        screens.silences.error = StackError.Forbidden(null)

        text(action).performClick()
        text("4 hours").performClick()

        text("Not extended. $REFUSED").assertIsDisplayed()
        assertEquals(emptyList<Any>(), screens.silences.saved)
    }

    private fun show() {
        val viewModel = screens.list()
        val templates = screens.templateList()
        compose.setContent {
            Themed(haptics = haptics) {
                SilenceListRoute(
                    onOpen = { opened += it.value },
                    onCreate = { opened += it?.name ?: "new" },
                    onSaveTemplate = { saved += it },
                    onEditTemplate = { opened += "edit ${it.name}" },
                    common = CommonLinks(onSignIn = { signIns++ }, onOpenSettings = { opened += "settings" }),
                    onBack = {},
                    viewModel = viewModel,
                    templateViewModel = templates,
                )
            }
        }
    }

    private fun text(text: String): SemanticsNodeInteraction = compose.onNodeWithText(text)
}
