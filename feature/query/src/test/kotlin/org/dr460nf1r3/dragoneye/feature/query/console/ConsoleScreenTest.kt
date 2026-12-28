package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.height
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleLinks
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class ConsoleScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val environment = ConsoleEnvironment()
    private var isSignedOut by mutableStateOf(false)
    private val opened = mutableListOf<String>()
    private val editor get() = compose.onNode(hasSetTextAction())

    @Test
    fun `a typed query runs with the action of the keyboard and shows its table`() {
        show()
        compose.onNodeWithText("Run").assertIsNotEnabled()
        type("up")
        compose.onNodeWithText("Run").assertIsEnabled()
        editor.performImeAction()
        compose.waitForIdle()
        compose.onNodeWithText("Stop").assertIsDisplayed()

        environment.answer(ready(CONSOLE_TABLE))
        compose.waitForIdle()

        compose.onNodeWithText("web-1:9100").assertIsDisplayed()
        compose.onNodeWithText("Run").assertIsDisplayed()
        val view = environment.viewer.views.single()
        assertTrue(view.widths.values.single() > 1)
    }

    // The height of a text is only real with the native graphics.
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `the button that runs the query is as high as the buttons next to it`() = assertOneHeight()

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(fontScale = 2f)
    fun `the buttons also have one height with a large font`() = assertOneHeight()

    private fun assertOneHeight() {
        show()
        val heights =
            listOf("Table", "Graph", "Run").map { name ->
                val bounds = compose.onNodeWithText(name).getUnclippedBoundsInRoot()
                bounds.height.value
            }

        assertEquals(List(heights.size) { heights.first() }, heights)
    }

    @Test
    fun `an entry of the list completes the query inside the brackets`() {
        show()
        type("up")
        type("{")
        editor.assertTextEquals("up{}")
        compose.onNodeWithText("job").performClick()
        compose.onNodeWithText("prometheus").performClick()

        editor.assertTextEquals("up{job=\"prometheus\"}")
        compose.onAllNodesWithText("prometheus").assertCountEquals(0)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w900dp-h800dp")
    fun `the list does not cover the result in a wide window`() {
        show()
        type("node_l")

        val entry = compose.onNodeWithText("node_load1").getUnclippedBoundsInRoot()
        val result = compose.onNodeWithText("Write a query", substring = true).getUnclippedBoundsInRoot()
        assertTrue("$entry covers $result", entry.right < result.left)
    }

    @Test
    fun `a hardware keyboard chooses an entry and runs the query`() {
        show()
        type("node_l")
        editor.performKeyInput {
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionDown)
        }
        compose.onNodeWithText("node_load5").assertIsSelected()
        editor.performKeyInput { pressKey(Key.Enter) }
        editor.assertTextEquals("node_load5")

        editor.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Enter) } }
        compose.waitForIdle()
        assertEquals("node_load5", past().single().expression)
    }

    @Test
    fun `the arrow keys go one entry at a time and stop at the ends of the list`() {
        show()
        type("node_l")
        editor.performKeyInput { pressKey(Key.DirectionDown) }
        compose.onNodeWithText("node_load1").assertIsSelected()

        editor.performKeyInput { repeat(9) { pressKey(Key.DirectionDown) } }
        compose.onNodeWithText("node_load5").assertIsSelected()
        editor.performKeyInput { repeat(9) { pressKey(Key.DirectionUp) } }
        compose.onNodeWithText("node_load1").assertIsSelected()
    }

    @Test
    fun `enter starts a new line while no entry is chosen`() {
        show()
        type("node_l")
        editor.performKeyInput { pressKey(Key.Enter) }

        editor.assertTextEquals("node_l\n")
    }

    @Test
    fun `tab takes the first entry, and escape closes the list`() {
        show()
        type("node_l")
        editor.performKeyInput { pressKey(Key.Escape) }
        compose.onAllNodesWithText("node_load1").assertCountEquals(0)

        compose.onNodeWithContentDescription("Show suggestions").performClick()
        editor.performKeyInput { pressKey(Key.Tab) }
        editor.assertTextEquals("node_load1")
    }

    @Test
    fun `back closes the list and not the screen`() {
        show()
        type("node_l")
        compose.onNodeWithText("node_load1").assertIsDisplayed()

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

        compose.onAllNodesWithText("node_load1").assertCountEquals(0)
        editor.assertTextEquals("node_l")
        assertFalse(compose.activity.isFinishing)
    }

    @Test
    fun `the button of the list says what it does and if there is nothing`() {
        show()
        type("up{")
        type("nothing")
        compose.onNodeWithContentDescription("Show suggestions").performClick()
        compose.onNodeWithText("No suggestions here").assertIsDisplayed()
        compose.onNodeWithContentDescription("Hide suggestions").performClick()

        compose.onAllNodesWithText("No suggestions here").assertCountEquals(0)
    }

    @Test
    fun `TalkBack reads the kind of an entry`() {
        show()
        type("rat")

        compose.onNodeWithContentDescription("PromQL query").assertIsDisplayed()
        compose.onNodeWithText("rate").assertIsDisplayed()
        compose.onNodeWithText("rate").assert(hasContentDescription("Function"))
    }

    @Test
    fun `without the stack the functions stay below a line with the reason`() {
        environment.catalog.error = StackError.Unreachable
        show()
        type("rat")

        compose.onNodeWithText("Server not reachable", substring = true).assertIsDisplayed()
        compose.onNodeWithText("rate").assertIsDisplayed()
    }

    @Test
    fun `an error of a later query stands above the last result`() {
        environment.answer(ready(CONSOLE_TABLE))
        show(ConsoleQuery("up"))
        environment.answer(PanelState.Failed(StackError.QueryFailed("parse error: unexpected end of input")))
        editor.performTextReplacement("sum(")
        compose.onNodeWithText("Run").performClick()

        compose.onNodeWithText("parse error", substring = true).assertIsDisplayed()
        compose.onNodeWithText("The result below is from: up").assertIsDisplayed()
        compose.onNodeWithText("web-1:9100").assertIsDisplayed()
    }

    @Test
    fun `a login that ended opens the login`() {
        environment.answer(PanelState.Failed(StackError.SignedOut))
        show(ConsoleQuery("up"))
        compose.onNodeWithText("Sign in").performClick()

        assertEquals(listOf("login"), opened)
    }

    @Test
    fun `an answer without series says so`() {
        environment.answer(ready())
        show(ConsoleQuery("missing"))

        compose.onNodeWithText("No data").assertIsDisplayed()
    }

    @Test
    fun `a graph has a period, and the choice of another one closes the sheet`() {
        show()
        compose.onNodeWithContentDescription("Time range", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Graph").performClick()
        compose.onNodeWithContentDescription("Time range: Last 1 hour").performClick()
        compose.onNodeWithText("Yesterday").performClick()
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Time range: Yesterday").assertIsDisplayed()
        compose.onNodeWithText("Quick").assertDoesNotExist()
    }

    @Test
    fun `the absolute time starts with the period of the query`() {
        val window = ConsoleQuery().window.copy(from = "now-2d", to = "now-1d")
        show(ConsoleQuery("up", ConsoleQuery.Mode.GRAPH, window))
        compose.onNodeWithContentDescription("Time range", substring = true).performClick()

        compose.onNodeWithText("Dec 25, 2026").assertIsDisplayed()
        compose.onNodeWithText("Dec 26, 2026").assertIsDisplayed()
    }

    @Test
    fun `a table that is not from now says from when it is`() {
        val window = ConsoleQuery().window.copy(from = "now-2d", to = "now-1d")
        show(ConsoleQuery("up", window = window))

        compose.onNodeWithContentDescription("Time range: now-2d to now-1d").assertIsDisplayed()
    }

    @Test
    fun `a saved query with a known name asks before it replaces the old one`() {
        runBlocking {
            environment.save(QueryLog.Saved(name = "Down", expression = "up == 0", mode = ConsoleQuery.Mode.TABLE))
        }
        show(ConsoleQuery("up == bool 0"))
        compose.onNodeWithContentDescription("Save the query").performClick()
        compose.onNodeWithText("Save").assertIsNotEnabled()
        nameField().performTextInput("Down ")
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        assertEquals(listOf("up == 0"), saved())

        compose.onNodeWithText("Replace").performClick()
        compose.waitForIdle()
        assertEquals(listOf("up == bool 0"), saved())
        compose.onNodeWithText("Saved as “Down”").assertIsDisplayed()
    }

    @Test
    fun `a full phone does not say that the query is saved`() {
        show(ConsoleQuery("up"))
        environment.logs.error = StackError.StorageFailed
        compose.onNodeWithContentDescription("Save the query").performClick()
        nameField().performTextInput("Up")
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Not saved", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Saved as “Up”").assertDoesNotExist()
    }

    @Test
    fun `the top bar opens the queries, and only a link has a way back`() {
        show()
        compose.onNodeWithContentDescription("Back").assertDoesNotExist()
        compose.onNodeWithContentDescription("History and saved queries").performClick()
        listOf("Targets", "Rules", "Stack health", "Settings").forEach { entry ->
            compose.onNodeWithContentDescription("More").performClick()
            compose.onNodeWithText(entry).performClick()
        }

        assertEquals(listOf("log", "targets", "rules", "health", "settings"), opened)
    }

    @Test
    fun `a console from a link goes back`() {
        show(ConsoleQuery("up"))
        compose.onNodeWithContentDescription("Back").performClick()

        assertEquals(listOf("back"), opened)
    }

    @Test
    @Config(qualifiers = "w860dp-h400dp-land")
    fun `a phone in landscape has the result next to the editor`() {
        environment.answer(ready(CONSOLE_TABLE))
        show(ConsoleQuery("up"))

        compose.onNodeWithText("web-1:9100").assertIsDisplayed()
        compose.onNodeWithText("Run").assertIsDisplayed()
    }

    @Test
    fun `without a session an empty result offers the login until the user signs in`() {
        show()
        compose.runOnIdle { isSignedOut = true }
        compose.onNodeWithText("Sign in").performClick()
        assertEquals(listOf("login"), opened)
        compose.runOnIdle { isSignedOut = false }
        compose.onNodeWithText("Sign in").assertDoesNotExist()
    }

    private fun type(text: String) {
        editor.performTextInput(text)
        compose.pauseTyping()
    }

    private fun nameField() = compose.onNode(hasSetTextAction() and hasText("Name"))

    private fun past() = log().past

    private fun saved() = log().saved.map { it.expression }

    private fun log() = runBlocking { environment.logs.log(SAMPLE_PROFILE.id).first() }

    private fun show(query: ConsoleQuery? = null) {
        val viewModel = environment.open(query)
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                ConsoleRoute(
                    key = ConsoleKey(query),
                    onBack = { opened += "back" },
                    links =
                        ConsoleLinks(
                            common =
                                CommonLinks(
                                    onOpenSettings = { opened += "settings" },
                                    onSignIn = { opened += "login" },
                                    onOpenStackHealth = { opened += "health" },
                                ),
                            onOpenLog = { opened += "log" },
                            onOpenTargets = { opened += "targets" },
                            onOpenRules = { opened += "rules" },
                        ),
                    isSignedOut = isSignedOut,
                    viewModel = viewModel,
                )
            }
        }
        compose.waitForIdle()
    }
}
