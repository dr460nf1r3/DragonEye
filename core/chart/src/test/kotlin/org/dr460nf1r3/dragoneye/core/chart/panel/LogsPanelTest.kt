package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported.Reason
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.logFrame
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.ZoneOffset

private val NOON = Instant.parse("2026-12-27T12:00:00Z")

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class LogsPanelTest {
    @get:Rule
    val compose = createComposeRule()

    private val restoration = StateRestorationTester(compose)
    private var data by mutableStateOf(linesUntil(100))

    @Test
    fun `starts with the newest line at the top`() {
        show(PanelContent.Logs())

        compose.onNodeWithText("line 100").assertIsDisplayed()
        assertTrue(compose.placeOf("line 100").top < compose.placeOf("line 99").top)
    }

    @Test
    fun `starts at the bottom when the oldest line is first`() {
        show(PanelContent.Logs(isNewestFirst = false))

        compose.onNodeWithText("line 100").assertIsDisplayed()
        assertTrue(compose.placeOf("line 100").top > compose.placeOf("line 99").top)
    }

    @Test
    fun `a few lines start at the top in both orders`() {
        data = linesUntil(2)
        show(PanelContent.Logs(isNewestFirst = false))

        assertTrue(compose.placeOf("line 1").top < 48.dp)
        assertTrue(compose.placeOf("line 2").top > compose.placeOf("line 1").top)
    }

    @Test
    fun `a refresh shows the new lines`() {
        var isNewestFirst by mutableStateOf(true)
        restoration.setContent { Panel(data, PanelContent.Logs(isNewestFirst = isNewestFirst), hasDetails = false) }
        data = linesUntil(103)
        compose.onNodeWithText("line 103").assertIsDisplayed()

        isNewestFirst = false
        data = linesUntil(106)
        compose.onNodeWithText("line 106").assertIsDisplayed()
    }

    @Test
    fun `a refresh does not move the lines that the user reads`() {
        show(PanelContent.Logs())
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(50)
        val place = compose.placeOf("line 50").top

        data = linesUntil(103)

        compose.onNodeWithText("line 50").assertIsDisplayed()
        assertTrue(compose.placeOf("line 50").top == place)
    }

    @Test
    fun `shows the time only when the panel has it`() {
        show(PanelContent.Logs(hasTime = true))

        compose.onNodeWithText("line 100").assertTextEquals("12:01:40.000\u202fPM · Info", "line 100")
    }

    @Test
    fun `leaves out the level when the panel hides it`() {
        show(PanelContent.Logs(hasLevel = false))

        compose.onNodeWithText("line 100").assertTextEquals("line 100")
    }

    /** The next refresh can move the line out of the time range while the user reads it. */
    @Test
    fun `a touch opens all of a line until the user closes it`() {
        show(PanelContent.Logs(), hasDetails = true)
        compose.onNodeWithText("line 100").performClick()
        compose.onNodeWithText("job: node").assertIsDisplayed()

        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("job: node").assertIsDisplayed()
        data = PanelData(emptyList(), errors = emptyMap())

        compose.onNodeWithText("No log lines").assertExists()
        compose.onNodeWithText("job: node").assertIsDisplayed()
    }

    @Test
    fun `a line is not a button in a card or when the panel has no details`() {
        var content by mutableStateOf(PanelContent.Logs(hasDetails = false) to true)
        restoration.setContent { Panel(data, content.first, content.second) }
        compose.onNodeWithText("line 100").assertHasNoClickAction()

        content = PanelContent.Logs() to false
        compose.onNodeWithText("line 100").assertHasNoClickAction()
    }

    @Test
    fun `says why it has no lines`() {
        data = PanelData(emptyList(), errors = emptyMap())
        var content by mutableStateOf<PanelContent>(PanelContent.Logs())
        restoration.setContent { Panel(data, content, hasDetails = false) }
        compose.onNodeWithText("No log lines").assertIsDisplayed()

        content = PanelContent.Unsupported("logs", Reason.LOG_SOURCE)
        compose.onNodeWithText("The app can only show the log lines of a Loki data source").assertIsDisplayed()

        content = PanelContent.Unsupported("logs", Reason.NO_LOKI)
        compose.onNodeWithText("Choose a Loki data source in the profile to see these log lines").assertIsDisplayed()
    }

    private fun show(
        content: PanelContent,
        hasDetails: Boolean = false,
    ) = restoration.setContent { Panel(data, content, hasDetails) }

    private fun linesUntil(last: Int): PanelData {
        val lines = (1..last).map { "line $it" to NOON.plusSeconds(it.toLong()).toEpochMilli() * NANOSECONDS }
        val labels = """{"job": "node", "level": "info"}"""
        return PanelData(listOf(logFrame(*lines.toTypedArray(), labels = labels)), errors = emptyMap())
    }

    private companion object {
        const val NANOSECONDS = 1_000_000L
    }
}

@Composable
private fun Panel(
    data: PanelData,
    content: PanelContent,
    hasDetails: Boolean,
) = Themed {
    PanelChart(
        panel = samplePanel(content),
        data = data,
        modifier = Modifier.size(width = 360.dp, height = 220.dp),
        range = TimeRange(start = NOON, end = NOON.plusSeconds(300)),
        zone = ZoneOffset.UTC,
        onPoint = { _: DataPoint -> }.takeIf { hasDetails },
    )
}
