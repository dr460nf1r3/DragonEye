package org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedAction
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.assistant.chat.NOW
import org.dr460nf1r3.dragoneye.feature.assistant.chat.SILENCE
import org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion
import org.dr460nf1r3.dragoneye.testing.fakes.sampleSilence
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h2000dp")
class SuggestionCardTest {
    @get:Rule
    val compose = createComposeRule()

    private var shown by mutableStateOf(suggestion())

    /** The user confirms what the card shows, so a value that is not there would be a hidden change. */
    @Test
    fun `each kind of suggestion shows its values, and the ones that it replaces`() {
        showCard()

        val texts =
            ACTIONS.associate { action ->
                shown = suggestion(action)
                action::class.simpleName to compose.texts()
            }

        assertShown(texts["Acknowledge"], "DiskFull", "instance = db1", "1 hr", "I look at it.", "by the assistant")
        assertShown(texts["CreateSilence"], "alertname =~ Disk.*|Postgres.*", "2 hr", "The backups are being removed.")
        assertShown(
            texts["ChangeSilence"],
            "Before: alertname = InstanceDown",
            "Before: until Jan 1, 1970",
            "Before: Maintenance",
        )
        assertShown(texts["ExtendSilence"], "Jan 1, 1970, 3:00", "Before: Jan 1, 1970, 1:00", "InstanceDown")
        assertShown(texts["EndSilence"], "InstanceDown", "Jan 1, 1970, 1:00", "Maintenance")
        assertShown(texts["CreateAnnotation"], "Databases", "Free space", "Disk of db1 is full", "incident", " to ")
        assertShown(texts["ChangeAnnotation"], "Before: Backup", "Before: backup", "Disk of db1 is full")
        assertShown(texts["DeleteAnnotation"], "Backup", "backup", "Dec 31, 2026")
        assertShown(texts["Star"], "Databases", "Add star")
        assertShown(texts["SaveQuery"], "Full disks", "node_filesystem_avail_bytes", "Before: up", "PromQL", "Graph")
        assertShown(
            texts["ChangeNotifications"],
            "team-db",
            "Before: All",
            "Not shown",
            "Before: Sound",
            "10:00",
            "Mon",
        )
    }

    @Test
    fun `a new annotation without a panel says which dashboards show it`() {
        showCard()

        val (ofDashboard, ofAll) =
            WITHOUT_PANEL.map { action ->
                shown = suggestion(action)
                compose.texts()
            }

        assertShown(ofDashboard, "Dashboard\nDatabases", "Panel\nAll")
        assertShown(ofAll, "Dashboard\nAll dashboards that show one of its tags", "incident")
        assertFalse(ofAll, "Panel" in ofAll)
    }

    /** A comment of another tool has no limit, and the user extends or ends its silence. */
    @Test
    fun `a text of the stack is there as a whole, with a number for each hidden sign`() {
        val long = "x".repeat(3_000) + "\u001B]anything\u0007 end"
        val shownText = "x".repeat(3_000) + """\u001B]anything\u0007 end"""
        val silence = sampleSilence(SilenceState.ACTIVE).copy(comment = long)
        val annotation = AnnotationDraft(text = long, tags = listOf("a"), start = NOW)
        val old =
            listOf(
                SuggestedAction.ExtendSilence(silence, minutes = 5),
                SuggestedAction.EndSilence(silence),
                SuggestedAction.DeleteAnnotation(id = 1, before = annotation),
            )
        val replaced =
            listOf(
                SuggestedAction
                    .ChangeSilence(before = silence, matchers = silence.matchers, minutes = 5, comment = "New"),
                SuggestedAction.ChangeAnnotation(id = 1, before = annotation, after = annotation.copy(text = "New")),
            )
        showCard()

        old.forEach { action ->
            shown = suggestion(action)
            assertShown(compose.texts(), "\n$shownText")
        }
        replaced.forEach { action ->
            shown = suggestion(action)
            assertShown(compose.texts(), "Before: $shownText")
        }
    }

    /** A regular expression with the names of many hosts is usual. */
    @Test
    fun `a long matcher is there as a whole`() {
        val hosts = List(200) { "host-$it.example.org" }.joinToString("|")
        val matcher = LabelMatcher(name = "instance", value = hosts, LabelMatcher.Operation.MATCHES)
        shown = suggestion(SILENCE.copy(matchers = listOf(matcher)))
        showCard()

        assertShown(compose.texts(), hosts)
    }

    @Test
    fun `a double tap on the check of an old suggestion confirms nothing`() {
        val taps = mutableListOf<String>()
        shown = suggestion(checkedAt = NOW - Duration.ofHours(1))
        showCard(SuggestionActions(onConfirm = { taps += "confirm" }, onCheck = { taps += "check" }))
        compose.onNodeWithText("Check again").performClick()
        assertEquals(listOf("check"), taps)

        compose.mainClock.autoAdvance = false
        shown = suggestion(status = SuggestionStatus.Open(isRenewed = true))
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Create silence").assertIsNotEnabled()

        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("Create silence").assertIsEnabled().performClick()
        assertEquals(listOf("check", "confirm"), taps)
    }

    @Test
    fun `only a suggestion with a form can be changed`() {
        showCard()

        val withoutForm =
            (ACTIONS + WITHOUT_PANEL).filter { action ->
                shown = suggestion(action)
                compose.waitForIdle()
                compose.onAllNodesWithText("Change").fetchSemanticsNodes().isEmpty()
            }

        assertEquals(
            listOf(
                "EndSilence",
                "DeleteAnnotation",
                "Star",
                "ChangeNotifications",
                "CreateAnnotation",
                "CreateAnnotation",
            ),
            withoutForm.map { it::class.simpleName },
        )
    }

    @Test
    fun `a result says whether something was changed`() {
        shown = suggestion(status = SuggestionStatus.Open(error = StackError.Unreachable))
        showCard()
        assertShown(compose.texts(), "Nothing was changed", "Create silence")

        val results =
            mapOf(
                SuggestionStatus.Failed(StackError.AnswerLost) to "The result is not known",
                SuggestionStatus.Failed() to "The result is not known",
                SuggestionStatus.Refused(SuggestionStatus.Reason.OUTDATED) to "changed or removed after the suggestion",
                SuggestionStatus.Refused(SuggestionStatus.Reason.READ_ONLY) to "Read only",
                SuggestionStatus.Done(undo = null) to "Done",
                SuggestionStatus.Undone to "Undone",
                SuggestionStatus.Changed to "Saved with your changes",
                SuggestionStatus.Dismissed to "Dismissed",
            )
        results.forEach { (result, text) ->
            shown = suggestion(status = result)
            assertShown(compose.texts(), text)
            listOf("Create silence", "Undo").forEach { compose.onNodeWithText(it).assertDoesNotExist() }
            compose.onNodeWithContentDescription("Dismiss the suggestion").assertDoesNotExist()
        }
    }

    private fun showCard(actions: SuggestionActions = SuggestionActions()) {
        compose.setContent { Themed { AtTime(NOW) { SuggestionCard(shown, actions) } } }
    }

    private fun assertShown(
        text: String?,
        vararg parts: String,
    ) = assertEquals("In ${text.orEmpty()}", emptyList<String>(), parts.filterNot { it in text.orEmpty() })

    private fun ComposeContentTestRule.texts(): String {
        waitForIdle()
        return onAllNodes(hasText("", substring = true), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }
            .joinToString("\n")
            .replace(oldChar = '\u202f', newChar = ' ')
    }
}
