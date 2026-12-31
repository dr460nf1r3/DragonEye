package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.silences.HOUR
import org.dr460nf1r3.dragoneye.feature.silences.NOW
import org.dr460nf1r3.dragoneye.feature.silences.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.silences.alert
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.feature.silences.silence
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class SilenceFormScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val screens = ScreenEnvironment()
    private val opened = mutableListOf<String>()
    private val zoneOfTheMachine = TimeZone.getDefault()
    private val haptics = FeltHaptics()
    private var closed = 0

    @Before
    fun travel() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
    }

    @After
    fun comeBack() {
        TimeZone.setDefault(zoneOfTheMachine)
    }

    @Test
    fun `the user writes a silence with a regular expression`() {
        screens.source.alerts += listOf(alert("DiskFull"), alert("CpuHot", instance = "db-1"))
        show()

        text("Label").performTextInput("instance")
        compose.onNodeWithContentDescription("Operator is").performScrollTo().performClick()
        text("=~ matches the regular expression").performClick()
        text("Value").performTextInput("node.*")
        text("Matches 1 alert now").assertIsDisplayed()
        find("Comment").performTextInput("Disk swap")
        find("Silence").performClick()

        text("Silence saved").assertIsDisplayed()
        assertEquals(listOf(HapticFeedbackType.Confirm), haptics.felt)
        val expected = LabelMatcher(name = "instance", value = "node.*", operation = LabelMatcher.Operation.MATCHES)
        assertEquals(
            listOf(expected),
            screens.silences.saved
                .single()
                .matchers,
        )
        text("Done").performClick()
        assertEquals(1, closed)
    }

    @Test
    fun `each mistake is at its field`() {
        show()

        find("Silence").performClick()

        val problem = "Enter the name of a label"
        text("Label").assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, problem))
        find(problem).assertIsDisplayed()
        find("Comment").assertTextContains("Enter a reason")
        assertEquals(0, screens.silences.saved.size)
    }

    @Test
    fun `the button that removes a matcher stays next to its field when the field has a mistake`() {
        show()
        val remove = compose.onNodeWithContentDescription("Remove matcher")
        val distance = { remove.getUnclippedBoundsInRoot().top - text("Label").getUnclippedBoundsInRoot().top }
        val before = distance()

        find("Silence").performClick()
        text("Label").performScrollTo()

        assertEquals(before, distance())
    }

    @Test
    fun `a wrong regular expression is at the value of its matcher`() {
        val matcher = LabelMatcher(name = "instance", value = "node(", operation = LabelMatcher.Operation.MATCHES)
        screens.silences.silences += silence("one").let { it.copy(matchers = it.matchers + matcher) }
        show(SilenceFormKey(silence = "one"))

        find("Save changes").performClick()

        find("node(").assertTextContains("Not a valid regular expression")
    }

    @Test
    fun `without a matcher the form explains the problem`() {
        show()

        compose.onNodeWithContentDescription("Remove matcher").performClick()
        find("Silence").performClick()

        find("Add a matcher that needs a value. The silence would otherwise match all alerts.").assertIsDisplayed()
    }

    /** The picker reads the clock of the machine and puts "Today" before the date of that day. */
    @Test
    fun `the end can be a date and a time in the zone of the phone`() {
        screens.silences.silences += silence("one", end = NOW + HOUR)
        show(SilenceFormKey(silence = "one"))

        compose
            .onAllNodesWithText("Other time")
            .onLast()
            .performScrollTo()
            .performClick()
        compose.onNodeWithText("Tuesday, March 17, 2026").performClick()
        text("OK").performClick()
        text("OK").performClick()
        find("Save changes").performClick()

        assertEquals(
            NOW + HOUR.multipliedBy(49),
            screens.silences.saved
                .single()
                .end,
        )
    }

    @Test
    fun `the start can be a date and a time in the zone of the phone`() {
        val end = NOW + HOUR.multipliedBy(100)
        val pending = silence(id = "one", state = SilenceState.PENDING, start = NOW + HOUR, end = end)
        screens.silences.silences += pending
        show(SilenceFormKey(silence = "one"))
        compose.onNodeWithText("Starts ", substring = true).assertTextContains("4:00", substring = true)

        compose
            .onAllNodesWithText("Other time")
            .onFirst()
            .performScrollTo()
            .performClick()
        compose.onNodeWithText("Tuesday, March 17, 2026").performClick()
        text("OK").performClick()
        text("Start time").assertIsDisplayed()
        text("OK").performClick()
        find("Save changes").performClick()

        assertEquals(
            NOW + HOUR.multipliedBy(49),
            screens.silences.saved
                .single()
                .start,
        )
    }

    @Test
    fun `an active silence has no choice for its start`() {
        screens.silences.silences += silence("one")

        show(SilenceFormKey(silence = "one"))

        text("End").assertExists()
        text("Start").assertDoesNotExist()
        text("Now").assertDoesNotExist()
    }

    @Test
    fun `the form shows the chosen period`() {
        show()
        find("1 hour").assertIsSelected()

        find("4 hours").performClick()

        find("4 hours").assertIsSelected()
        find("1 hour").assertIsNotSelected()
    }

    @Test
    fun `another end is no period, also if it is one hour from now`() {
        screens.silences.silences += silence("one", end = NOW + HOUR)
        show(SilenceFormKey(silence = "one"))
        find("1 hour").assertIsNotSelected()

        find("1 hour").performClick()
        find("1 hour").assertIsSelected()
        compose
            .onAllNodesWithText("Other time")
            .onLast()
            .performScrollTo()
            .performClick()
        repeat(2) { text("OK").performClick() }

        listOf("1 hour", "4 hours", "1 day").forEach { find(it).assertIsNotSelected() }
    }

    @Test
    fun `a matching alert opens`() {
        screens.source.alerts += alert("DiskFull")
        show(SilenceFormKey(fingerprint = "DiskFull/node-1"))

        compose.onNodeWithText("Matches 1 alert now").performScrollTo()
        compose.onNodeWithText("instance: node-1").performScrollTo().performClick()

        assertEquals(listOf("DiskFull/node-1"), opened)
    }

    @Test
    fun `the undo closes the form`() {
        saveOne()

        text("Undo").performClick()

        compose.runOnIdle { assertEquals(1, closed) }
    }

    @Test
    fun `an undo without an answer cannot run a second time`() {
        saveOne()
        screens.silences.areAnswersLost = true

        text("Undo").performClick()

        text("No answer").assertIsDisplayed()
        text("Undo").assertIsNotEnabled()
        text("Done").performClick()
        assertEquals(1, closed)
    }

    @Test
    fun `a refused save shows the reason`() {
        screens.silences.silences += silence("one")
        show(SilenceFormKey(silence = "one"))
        screens.silences.error = StackError.Forbidden(reason = null)

        find("Save changes").performClick()

        find("Not saved").assertIsDisplayed()
        find("Not permitted. Nothing was changed. Your account does not have the role for this.").assertIsDisplayed()
    }

    @Test
    fun `a save without an answer tells the user to check first, and keeps the form`() {
        screens.silences.silences += silence("one")
        screens.silences.areAnswersLost = true
        show(SilenceFormKey(silence = "one"))

        find("Save changes").performClick()

        find("No answer").assertIsDisplayed()
        find("The change may be saved or not. Check the current state before you repeat it.").assertIsDisplayed()
        find("Save changes").assertIsDisplayed()
    }

    @Test
    fun `the menu of the form makes a template of what is in it`() {
        show()
        find("Comment").performTextInput("Disk swap")

        compose.onNodeWithContentDescription("More").performClick()
        text("Save as template").performClick()

        assertEquals(listOf("template of Disk swap"), opened)
        assertEquals(0, screens.silences.saved.size)
    }

    private fun saveOne() {
        screens.source.alerts += alert("DiskFull")
        show(SilenceFormKey(fingerprint = "DiskFull/node-1"))
        find("Comment").performTextInput("Disk swap")
        find("Silence").performClick()
    }

    private fun show(key: SilenceFormKey = SilenceFormKey()) {
        val viewModel = screens.form(key)
        compose.setContent {
            Themed(haptics = haptics) {
                SilenceFormRoute(
                    key = key,
                    onBack = { closed++ },
                    onSignIn = {},
                    onOpenAlert = { opened += it.value },
                    onSaveTemplate = { opened += "template of ${it.comment}" },
                    viewModel = viewModel,
                )
            }
        }
    }

    private fun text(text: String): SemanticsNodeInteraction = compose.onNodeWithText(text)

    // The picker of Material writes "Today" before the day on which the test runs.
    private fun find(text: String) = text(text).performScrollTo()
}
