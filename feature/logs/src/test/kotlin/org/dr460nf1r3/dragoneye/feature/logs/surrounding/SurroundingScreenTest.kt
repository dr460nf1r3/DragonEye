package org.dr460nf1r3.dragoneye.feature.logs.surrounding

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingResult
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.logs.LOGS_NOW
import org.dr460nf1r3.dragoneye.feature.logs.LOGS_PROFILE
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsLinks
import org.dr460nf1r3.dragoneye.feature.logs.navigation.SurroundingKey
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogSettingsStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.own
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

private const val COUNT = 200

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp")
class SurroundingScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val source = FakeLogSource()
    private val searches = mutableListOf<LogSearch>()

    @Test
    fun `the open line is in the middle and highlighted`() {
        store(around = COUNT)
        show()

        val row = compose.onNode(hasStateDescription("The line that you opened")).assertIsDisplayed()
        val texts = row.fetchSemanticsNode().config[SemanticsProperties.Text].joinToString()
        assertEquals(true, OPEN_LINE.text in texts)
        val bounds = row.getUnclippedBoundsInRoot()
        val height = compose.onRoot().getUnclippedBoundsInRoot().run { bottom - top }
        assertEquals("The row is in the middle", true, abs((bounds.top - height / 2).value) < 80)
        compose.onNodeWithText("newer 1", substring = true).assertIsDisplayed()
        compose.onNodeWithText("older 1", substring = true).assertIsDisplayed()
    }

    @Test
    fun `newer lines above the visible ones do not move them`() {
        store(around = COUNT)
        show()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Load newer lines"))
        val last = hasText("newer 100", substring = true)
        val before = compose.onNode(last).getUnclippedBoundsInRoot()

        compose.onNodeWithText("Load newer lines").performClick()
        compose.waitForIdle()

        assertEquals(before, compose.onNode(last).getUnclippedBoundsInRoot())
        compose.onNodeWithText("newer 101", substring = true).assertExists()
    }

    @Test
    fun `older lines load at the other end, and both ends say that they are complete`() {
        store(around = 150)
        show()

        scrollTo("Load older lines")
        compose.onNodeWithText("Load older lines").performClick()
        compose.waitForIdle()
        scrollTo("No older lines in the 7 days before this line")
        scrollTo("Load newer lines")
        compose.onNodeWithText("Load newer lines").performClick()
        compose.waitForIdle()
        scrollTo("No newer lines yet")
    }

    @Test
    fun `the button of the bar opens the stream and the time of the lines in the log screen`() {
        source.stored += listOf(OPEN_LINE, NEWER_LINES.first(), OLDER_LINES.last())
        show()

        compose.onNodeWithContentDescription("Open in the log screen").performClick()

        val from = OLDER_LINES.last().time.toEpochMilli()
        val window = TimeWindow(from = "$from", to = "${LOGS_NOW.toEpochMilli() + 1}")
        assertEquals(listOf(LogSearch(STREAM, window, source = "panel-loki")), searches)
        assertEquals(setOf("panel-loki"), source.queries.map { it.source }.toSet())
    }

    @Test
    fun `a line opens its details, which do not lead to other surrounding lines`() {
        source.stored += listOf(OPEN_LINE, OLDER_LINES.last())
        show()

        compose.onNodeWithText("GET /health", substring = true).performClick()

        compose.onNodeWithText("Copy the line").assertIsDisplayed()
        compose.onAllNodesWithText("Show surrounding lines").assertCountEquals(0)
    }

    @Test
    fun `an error has a retry, and an ended session the login`() {
        source.failure = StackError.Unreachable
        source.stored += OPEN_LINE
        show()
        source.failure = null
        compose.onNodeWithText("Try again").performClick()
        compose.waitForIdle()
        compose.onNodeWithText(OPEN_LINE.text).assertIsDisplayed()

        assertEquals(StackError.SignedOut, surroundingState().signedOut().result.problem)
        val loaded = surroundingState(SurroundingResult(surroundingLines()))
        assertEquals("The lines stay", loaded, loaded.signedOut())
    }

    private fun scrollTo(text: String) {
        val item: SemanticsMatcher = hasText(text)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(item)
        compose.onNode(item).assertIsDisplayed()
    }

    private fun store(around: Int) {
        source.stored += OPEN_LINE
        source.stored += (1..around).map { near("newer $it", nanoseconds = it.toLong()) }
        source.stored += (1..around).map { near("older $it", nanoseconds = -it.toLong()) }
    }

    private fun near(
        text: String,
        nanoseconds: Long,
    ): LogLine = OPEN_LINE.copy(time = OPEN_LINE.time.plusNanos(nanoseconds), text = "$text.")

    private fun show() {
        val key = SurroundingKey(surroundingState().place.copy(source = "panel-loki"))
        val viewModel = viewModel(key)
        compose.setContent {
            Themed {
                SurroundingRoute(
                    key = key,
                    onBack = {},
                    links = LogsLinks(onOpenLogs = { searches += it }),
                    isSignedOut = false,
                    viewModel = viewModel,
                )
            }
        }
        compose.waitForIdle()
    }

    private fun viewModel(key: SurroundingKey) =
        SurroundingViewModel(
            key = key,
            own = FakeProfileStore(LOGS_PROFILE).own(FakeSessions()),
            store = FakeLogSettingsStore(),
            clock = fixedClock(),
            runs = surroundingRuns(source),
        )
}
