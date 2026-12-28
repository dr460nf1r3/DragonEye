package org.dr460nf1r3.dragoneye.feature.logs.screen

import android.content.ClipboardManager
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.logs.LogPage
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.logs.LOGS_PROFILE
import org.dr460nf1r3.dragoneye.feature.logs.LogsEnvironment
import org.dr460nf1r3.dragoneye.feature.logs.NODE
import org.dr460nf1r3.dragoneye.feature.logs.lineBefore
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogLink
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsKey
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsLinks
import org.dr460nf1r3.dragoneye.feature.logs.navigation.RelatedSearch
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1200dp")
class LogsScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val environment = LogsEnvironment()
    private val sent get() = environment.source.queries.map { it.expression }
    private var isSignedOut by mutableStateOf(false)
    private val opened = mutableListOf<String>()

    @Test
    fun `the user chooses a label and its value and runs the query`() {
        show()
        compose.onNodeWithText("Run").assertIsNotEnabled()
        compose.onNodeWithText("Add label").performClick()
        compose.onNodeWithText("job").performClick()
        compose.onNodeWithText("node").performClick()
        compose.onNodeWithText("Run").performClick()

        compose.onNodeWithText("line 0", substring = true).assertIsDisplayed()
        assertEquals(listOf(NODE), sent)
    }

    @Test
    fun `the user writes a label that Loki does not list`() {
        show()
        compose.onNodeWithText("Add label").performClick()
        compose.onAllNodes(hasSetTextAction()).onLast().performTextInput("not a name")
        compose.onAllNodesWithText("Use", substring = true).assertCountEquals(0)
        compose.onAllNodes(hasSetTextAction()).onLast().performTextReplacement("pod")
        compose.onNodeWithText("Use “pod”").performClick()
        compose.onNodeWithText("Does not match").performClick()
        compose.onAllNodes(hasSetTextAction()).onLast().performTextInput("web-(")
        compose.onNodeWithText("Apply").assertIsNotEnabled()
        compose.onAllNodes(hasSetTextAction()).onLast().performTextReplacement("web-.+")
        compose.onNodeWithText("Apply").performClick()

        compose.onNodeWithText("""pod!~"web-.+"""").assertIsDisplayed()
        compose.onNodeWithText("Loki needs at least one label", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Run").assertIsNotEnabled()
    }

    @Test
    fun `a regular expression takes more than one value from the list`() {
        environment.source.stored += lineBefore(minutes = 9).copy(stream = LogStream(mapOf("job" to "a.b")))
        show(LogSearch(NODE))
        compose.onNodeWithText("""job="node"""").performClick()
        compose.onNodeWithText("Matches").performClick()
        compose.onNodeWithText("a.b").performClick()
        compose.onNodeWithText("Apply").performClick()

        compose.onNodeWithText("""job=~"node|a\\.b"""").assertIsDisplayed()
        assertEquals("Only the button runs a query", listOf(NODE), sent)
    }

    @Test
    fun `a matcher can go`() {
        show(LogSearch("""{job="node", level="info"}"""))
        compose.onNodeWithText("""level="info"""").performClick()
        compose.onNodeWithText("Remove").performClick()
        compose.onNodeWithText("Run").performClick()
        compose.waitForIdle()

        assertEquals(NODE, sent.last())
    }

    @Test
    fun `the user adds a line filter and removes it`() {
        show(LogSearch(NODE))
        compose.onNode(hasSetTextAction()).performTextInput("time(out")
        compose.onNodeWithText("Regular expression").performClick()
        compose.onNodeWithContentDescription("Add the line filter").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextReplacement("time.?out")
        compose.onNodeWithContentDescription("Add the line filter").performClick()
        compose.onNodeWithText("Run").performClick()
        compose.waitForIdle()
        assertEquals("""{job="node"} |~ "time.?out"""", sent.last())

        compose.onNodeWithText("""|~ "time.?out"""").performClick()
        compose.onNodeWithText("Run").performClick()
        compose.waitForIdle()
        assertEquals(NODE, sent.last())
    }

    @Test
    fun `the field shows the query of the builder, and the builder does not open for another one`() {
        show(LogSearch(NODE))
        compose.onNodeWithText("Code").performClick()
        compose.onNode(hasSetTextAction() and hasText(NODE)).performTextInput(" | json")
        compose.onNodeWithText("Builder").assertIsNotEnabled()
        compose.onNodeWithText("The builder cannot show this query.").assertIsDisplayed()

        compose.onNode(hasSetTextAction()).performTextReplacement("""{job="api"}""")
        compose.onNodeWithText("Builder").assertIsEnabled().performClick()
        compose.onNodeWithText("""job="api"""").assertIsDisplayed()
    }

    @Test
    fun `a line opens with all it has, and a filter closes it and runs`() {
        show(LogSearch(NODE))
        openLine("line 1")
        compose.onNodeWithText("Dec 27, 2026, 2:28:00.000000000\u202fPM").assertIsDisplayed()
        inDetail("request_id")
        compose.onNodeWithText("req-0001").assertIsDisplayed()
        inDetail("msg")

        compose.onNodeWithContentDescription("Actions for msg").performClick()
        compose.onAllNodesWithText("Filter for this value").assertCountEquals(0)
        compose.onNodeWithText("Copy the value").performClick()
        compose.waitForIdle()
        assertEquals("line 1", copied())

        inDetail("request_id")
        compose.onNodeWithContentDescription("Actions for request_id").performClick()
        compose.onNodeWithText("Filter out this value").performClick()
        compose.waitForIdle()

        assertEquals("""{job="node"} | request_id!="req-0001"""", sent.last())
        compose.onAllNodesWithText("Copy the line").assertCountEquals(0)
    }

    @Test
    fun `the whole line goes to the clipboard`() {
        show(LogSearch(NODE))
        openLine("line 1")
        compose.onNodeWithText("Copy the line").performClick()
        compose.waitForIdle()

        assertEquals("""level=info msg="line 1"""", copied())
    }

    @Test
    fun `back closes the sheet and not the screen`() {
        show(LogSearch(NODE))
        compose.onNodeWithText("line 1", substring = true).performClick()
        compose.onNodeWithText("Copy the line").assertIsDisplayed()

        val sheet = ShadowDialog.getLatestDialog() as ComponentDialog
        compose.runOnUiThread { sheet.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()

        compose.onAllNodesWithText("Copy the line").assertCountEquals(0)
        assertEquals(emptyList<String>(), opened)
    }

    @Test
    @Config(qualifiers = WIDE)
    fun `the back gesture closes the pane, and a cancelled one does not`() {
        show(LogSearch(NODE))
        compose.onNodeWithText("Choose a line").assertIsDisplayed()
        compose.onNodeWithText("line 1", substring = true).performClick()
        val back = compose.activity.onBackPressedDispatcher
        val start = backEvent(touchX = 0f, progress = 0f)

        compose.runOnUiThread {
            back.dispatchOnBackStarted(start)
            back.dispatchOnBackProgressed(backEvent(touchX = 80f, progress = 0.5f))
        }
        compose.runOnUiThread { back.dispatchOnBackCancelled() }
        compose.onNodeWithText("Copy the line").assertIsDisplayed()

        compose.runOnUiThread { back.dispatchOnBackStarted(start) }
        compose.runOnUiThread { back.onBackPressed() }
        compose.onNodeWithText("Choose a line").assertIsDisplayed()
    }

    @Test
    fun `the end of the list loads the older lines`() {
        val many = LogsEnvironment(lines = 45, limit = 20)
        show(LogSearch(NODE), many)
        assertEquals(1, many.source.queries.size)

        list().performScrollToNode(hasText("line 19", substring = true))
        compose.waitForIdle()
        list().performScrollToNode(hasText("line 39", substring = true))
        compose.waitForIdle()
        list().performScrollToNode(hasText("No older lines in this period"))

        compose.onNodeWithText("line 44", substring = true).assertIsDisplayed()
        assertEquals(3, many.source.queries.size)
    }

    @Test
    fun `an error of older lines stays until the user asks again`() {
        val short = LogsEnvironment(limit = 2)
        val source = SecondPageFails(short.source)
        show(LogSearch(NODE), model = short.open(LogSearch(NODE), from = source))
        compose.onNodeWithText("Older lines did not load").assertIsDisplayed()
        assertEquals(2, source.requests)

        compose.onNodeWithText("Try again").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("line 4", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a pull loads the lines again`() {
        show(LogSearch(NODE))
        compose.onNodeWithText("line 0", substring = true).performTouchInput { swipeDown(endY = bottom + 1500f) }
        compose.waitForIdle()

        assertEquals(listOf(NODE, NODE), sent)
    }

    @Test
    fun `a new query starts at the top of the list`() {
        val many = LogsEnvironment(lines = 45)
        show(LogSearch(NODE), many)
        list().performScrollToNode(hasText("line 40", substring = true))
        openLine("line 40")
        inDetail("request_id")
        compose.onNodeWithContentDescription("Actions for request_id").performClick()
        compose.onNodeWithText("Filter for this value").performClick()
        compose.waitForIdle()

        assertEquals(2, many.source.queries.size)
        compose.onNodeWithText("Run").assertIsDisplayed()
    }

    @Test
    fun `the display of the lines changes at once`() {
        show(LogSearch(NODE))
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Display and limit").performClick()
        compose.onNodeWithText("Wrap long lines").performClick()
        compose.onNodeWithText("2,000").performClick()
        compose.waitForIdle()

        assertEquals(
            false to 2_000,
            environment.settings.settings.value
                .run { isWrapped to limit },
        )
    }

    @Test
    fun `without a data source the screen leads to the profile`() {
        show(from = LogsEnvironment(profile = LOGS_PROFILE.copy(lokiUid = null)))
        compose.onNodeWithText("Open the profile").performClick()

        assertEquals(listOf("profile"), opened)
    }

    @Test
    fun `an error of the first run has the text of Loki`() {
        environment.source.failure = StackError.QueryFailed("parse error at line 1, col 14")
        show(LogSearch(NODE))

        compose.onNodeWithText("parse error at line 1, col 14").assertIsDisplayed()
    }

    private fun backEvent(
        touchX: Float,
        progress: Float,
    ) = BackEventCompat(touchX = touchX, touchY = 0f, progress = progress, swipeEdge = BackEventCompat.EDGE_LEFT)

    // The sheet first has half of the height, and a tap does not reach what is below the window.
    private fun openLine(text: String) {
        compose.onNodeWithText(text, substring = true).performClick()
        compose.onNodeWithText("Copy the line").performTouchInput { swipeUp(endY = top - 1000f) }
        compose.waitForIdle()
    }

    private fun inDetail(name: String) {
        compose
            .onAllNodes(hasScrollToNodeAction())
            .onLast()
            .performScrollToNode(hasContentDescription("Actions for $name"))
    }

    private fun list() = compose.onNode(hasScrollToNodeAction())

    @Test
    fun `a link without a common label says which labels it has and leads to the builder`() {
        show(RelatedSearch(listOf(LabelMatcher(name = "pod", value = "web")), LogSearch.LAST_HOUR))
        compose.onNodeWithText("labels in this period: pod.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Build a query").performClick()

        compose.onNodeWithText("Add label").assertIsDisplayed()
    }

    @Test
    fun `a link asks for the labels again after an error`() {
        environment.source.failure = StackError.Unreachable
        show(RelatedSearch(listOf(LabelMatcher(name = "job", value = "node")), LogSearch.LAST_HOUR))
        environment.source.failure = null
        compose.onNodeWithText("Try again").performClick()
        compose.waitForIdle()

        assertEquals(listOf(NODE), sent)
    }

    @Test
    fun `without a session an empty result offers the login until the user signs in`() {
        isSignedOut = true
        show()
        compose.onNodeWithText("Sign in").assertIsDisplayed()

        compose.runOnIdle { isSignedOut = false }
        compose.onNodeWithText("Sign in").assertDoesNotExist()
    }

    private fun copied(): String? {
        val clipboard = compose.activity.getSystemService(ClipboardManager::class.java)
        return clipboard.primaryClip
            ?.getItemAt(0)
            ?.text
            ?.toString()
    }

    private fun show(
        link: LogLink? = null,
        from: LogsEnvironment = environment,
        model: LogsViewModel = from.open(link),
    ) {
        compose.setContent {
            Themed {
                LogsRoute(
                    key = LogsKey(link),
                    onBack = { opened += "back" },
                    links = LogsLinks(onOpenLog = { opened += "log" }, onOpenProfile = { opened += "profile" }),
                    isSignedOut = isSignedOut,
                    viewModel = model,
                )
            }
        }
        compose.waitForIdle()
    }

    private class SecondPageFails(
        private val source: LogSource,
    ) : LogSource by source {
        var requests = 0

        override fun lines(
            profile: Profile,
            query: LogQuery,
        ): Flow<Outcome<LogPage>> =
            if (++requests == 2) flowOf(Outcome.Failure(StackError.Unreachable)) else source.lines(profile, query)
    }
}
