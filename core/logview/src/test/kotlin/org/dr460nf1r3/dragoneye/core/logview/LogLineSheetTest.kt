package org.dr460nf1r3.dragoneye.core.logview

import android.content.ClipboardManager
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.logs.logql.FilterPlace
import org.dr460nf1r3.dragoneye.core.logs.logql.LineFilterRequest
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.ZoneOffset

private val HEADINGS =
    listOf("Labels of the stream", "Structured metadata", "Labels from the query", "Fields of the line")

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp-xxhdpi")
class LogLineSheetTest {
    @get:Rule
    val compose = createComposeRule()

    private val filters = mutableListOf<LineFilterRequest>()
    private var closed = 0

    @Test
    fun `shows the labels of each group and the fields of the text`() {
        show(DETAILED_LINE)

        compose.onNodeWithText("Error").assertIsDisplayed()
        HEADINGS.forEach { assertShown(hasText(it)) }
        listOf("job" to "node", "request_id" to "7f3a", "status" to "500", "path" to "/var/lib/data").forEach {
            assertShown(hasText(it.first) and hasText(it.second))
        }
    }

    @Test
    fun `leaves out what the line does not have`() {
        show(LogLine(time = NOON, text = "plain", stream = LogStream(emptyMap())))

        compose.onNodeWithText("plain").assertIsDisplayed()
        HEADINGS.forEach { compose.onAllNodesWithText(it).assertCountEquals(0) }
    }

    /** The largest line of Loki. The list only has its start. */
    @Test
    fun `shows the end of the text of a long line`() {
        show(line("word ".repeat(LONGEST / 5) + "end"))

        compose.waitFor("the text is not shown") {
            compose.onAllNodesWithText("word word", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        assertShown(hasText("word end", substring = true))
    }

    @Test
    fun `a long value is cut in its row, but not in the clipboard`() {
        val value = "x".repeat(250 * 1024)
        show(LogLine(time = NOON, text = """{"payload":"$value"}""", stream = LogStream(mapOf("job" to value))))
        compose.waitFor("the text is not shown") {
            compose.onAllNodesWithText("payload", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        val start = "x".repeat(SHOWN_CHARACTERS) + "… [${value.length} "
        listOf("job", "payload").forEach { name ->
            assertShown(hasText(name) and hasText(start, substring = true))
        }
        choose("payload", action = "Copy the value")

        assertEquals(value, copied())
    }

    @Test
    fun `hidden characters are visible, but the clipboard has the exact text`() {
        val value = "\u001B[31mred\u001B[0m \u202Edlo"
        show(LogLine(time = NOON, text = value, stream = LogStream(mapOf("job" to value))))

        compose.onNodeWithText("red \\u202Edlo").assertExists()
        compose.onNodeWithText("""\u001B[31mred\u001B[0m \u202Edlo""", substring = true).assertExists()
        compose.onNodeWithText("Copy the line").performClick()
        assertEquals(value, copied())
        choose("job", action = "Copy the value")
        assertEquals(value, copied())
    }

    @Test
    fun `a filter has the place of its label and closes the sheet`() {
        show(DETAILED_LINE)

        choose("job", action = "Filter for this value")
        choose("request_id", action = "Filter out this value")
        choose("status", action = "Filter for this value")

        val expected =
            listOf(
                LineFilterRequest(label = "job", value = "node", place = FilterPlace.SELECTOR, isWanted = true),
                LineFilterRequest(label = "request_id", value = "7f3a", place = FilterPlace.PIPELINE, isWanted = false),
                LineFilterRequest(label = "status", value = "500", place = FilterPlace.PIPELINE, isWanted = true),
            )
        assertEquals(expected to 3, filters to closed)
    }

    @Test
    fun `without a query to change, a label can only be copied`() {
        show(DETAILED_LINE, onFilter = null)

        openMenu("job")

        compose.onNodeWithText("Copy the value").assertIsDisplayed()
        compose.onAllNodesWithText("Filter for this value").assertCountEquals(0)
    }

    @Test
    fun `the way to the lines around the line closes the sheet`() {
        val opened = mutableListOf<LogLine>()
        compose.setContent {
            Themed {
                LogLineSheet(
                    line = DETAILED_LINE,
                    zone = ZoneOffset.UTC,
                    onDismiss = { closed++ },
                    onShowSurrounding = { opened += it },
                )
            }
        }

        compose.onNodeWithText("Show surrounding lines").performClick()

        assertEquals(listOf(DETAILED_LINE) to 1, opened to closed)
    }

    private fun copied() =
        RuntimeEnvironment
            .getApplication()
            .getSystemService(ClipboardManager::class.java)
            .primaryClip
            ?.getItemAt(0)
            ?.text

    private fun choose(
        label: String,
        action: String,
    ) {
        openMenu(label)
        compose.onNodeWithText(action).performClick()
    }

    private fun openMenu(label: String) {
        val button = hasContentDescription("Actions for $label")
        assertShown(button)
        compose.onNode(button).performClick()
    }

    private fun assertShown(matcher: SemanticsMatcher) {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(matcher)
        compose.onNode(matcher).assertIsDisplayed()
    }

    private fun show(
        line: LogLine,
        onFilter: ((LineFilterRequest) -> Unit)? = { filters += it },
    ) = compose.setContent {
        Themed { LogLineSheet(line = line, zone = ZoneOffset.UTC, onDismiss = { closed++ }, onFilter = onFilter) }
    }

    private companion object {
        const val LONGEST = 256 * 1024
    }
}
