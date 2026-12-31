package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.chart.TableControl
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.testing.fakes.logFrame
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneOffset

private const val SECOND = 1_000_000_000L
private const val LABELS = """{"job": "node", "host": "web-1"}"""

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class LogsTablePanelTest {
    @get:Rule
    val compose = createComposeRule()

    private val restoration = StateRestorationTester(compose)
    private val old = "old line" to SECOND
    private val new = "new line" to 2 * SECOND
    private var data by mutableStateOf(dataOf(old, new))
    private val columns = LogsTableContent(columns = listOf("job", "Line"))

    @Test
    fun `shows the chosen columns, the newest line first`() {
        show(columns)

        val (first, second) = listOf("new", "old").map { compose.onNode(rowOf("$it line")).assertIsDisplayed() }
        assertTrue(first.fetchSemanticsNode().positionInRoot.y < second.fetchSemanticsNode().positionInRoot.y)
        first.assertHasNoClickAction()
    }

    @Test
    fun `the oldest line can be the first one`() {
        show(columns.copy(isNewestFirst = false))

        val (first, second) = listOf("old", "new").map { compose.onNode(rowOf("$it line")).fetchSemanticsNode() }
        assertTrue(first.positionInRoot.y < second.positionInRoot.y)
    }

    /** The next refresh can remove its row. */
    @Test
    fun `a touch opens the line of its row until the user closes it`() {
        show(columns, isLarge = true)

        compose.onNode(rowOf("old line")).performClick()
        compose.onNode(hasText("host") and hasText("web-1")).assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()
        data = dataOf(new)

        compose.onNodeWithText("old line").assertIsDisplayed()
        compose.onNode(rowOf("old line")).assertDoesNotExist()
    }

    @Test
    fun `a panel without details opens the values of the row`() {
        show(columns.copy(hasDetails = false), isLarge = true)

        compose.onNode(rowOf("old line")).performClick()

        compose.onNodeWithText("Values of the row").assertIsDisplayed()
        compose.onNodeWithText("host").assertDoesNotExist()
    }

    @Test
    fun `a panel whose columns are not in the result says that it has no lines`() {
        show(LogsTableContent(columns = listOf("nothing")))

        compose.onNodeWithText("No log lines").assertIsDisplayed()
    }

    @Test
    fun `the user sorts and filters the lines, and a row still opens its own one`() {
        val control = TableControl()
        show(columns, isLarge = true, control = control)

        compose.onNode(hasText("Line") and hasStateDescription("Not sorted")).performClick()
        compose.runOnIdle { control.search.setTextAndPlaceCursorAtEnd("old") }
        compose.onNode(rowOf("new line")).assertDoesNotExist()
        compose.onNode(rowOf("old line")).performClick()

        compose.onNode(hasText("host") and hasText("web-1")).assertIsDisplayed()
        compose.onAllNodesWithText("old line").assertCountEquals(2)
    }

    private fun rowOf(line: String) = hasContentDescription("job: node, Line: $line")

    private fun dataOf(vararg lines: Pair<String, Long>) =
        PanelData(listOf(logFrame(*lines, labels = LABELS)), errors = emptyMap())

    private fun show(
        content: LogsTableContent,
        isLarge: Boolean = false,
        control: TableControl? = null,
    ) = restoration.setContent {
        Themed {
            PanelChart(
                panel = samplePanel(content),
                data = data,
                modifier = Modifier.size(width = 360.dp, height = 220.dp),
                zone = ZoneOffset.UTC,
                touch = ANY_TOUCH.copy(table = control).takeIf { isLarge },
            )
        }
    }
}
