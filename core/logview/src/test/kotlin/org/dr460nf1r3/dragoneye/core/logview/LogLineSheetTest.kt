package org.dr460nf1r3.dragoneye.core.logview

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp-xxhdpi")
class LogLineSheetTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `shows the labels of each group and the fields of the text`() {
        show(DETAILED_LINE)

        compose.onNodeWithText("Error", substring = true).assertIsDisplayed()
        listOf("Labels of the stream", "Structured metadata", "Labels from the query", "Fields of the line").forEach {
            compose.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }
        listOf("job: node", "request_id: 7f3a", "status: 500").forEach {
            compose.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithText("/var/lib/data").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `leaves out what the line does not have`() {
        show(LogLine(time = NOON, text = "plain", stream = LogStream(emptyMap())))

        compose.onNodeWithText("plain").assertIsDisplayed()
        listOf("Labels of the stream", "Structured metadata", "Labels from the query", "Fields of the line").forEach {
            compose.onAllNodesWithText(it).assertCountEquals(0)
        }
    }

    /** The largest line of Loki. The list only has its start. */
    @Test
    fun `shows the whole text of a long line`() {
        val text = "word ".repeat(LONGEST / 5) + "end"

        show(line(text))

        compose.onNodeWithText(text).assertIsDisplayed()
    }

    private fun show(line: LogLine) = compose.setContent { Themed { LogLineSheet(line, SHOWN_TIME, onDismiss = {}) } }

    private companion object {
        const val LONGEST = 256 * 1024
    }
}
