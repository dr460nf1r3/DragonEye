package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery.Mode
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val CLEAR = "Delete the history"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class QueryLogScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val restoration = StateRestorationTester(compose)
    private val environment = QueryLogEnvironment()
    private val haptics = FeltHaptics()
    private var isSignedOut = false
    private var signIns = 0
    private val opened = mutableListOf<NavKey>()
    private val logs = mutableListOf<String>()
    private val navigator =
        object : Navigator {
            override fun open(key: NavKey) {
                opened += key
            }

            override fun back() = Unit
        }

    @Test
    fun `a tap opens the query in the console`() {
        show()
        compose.onNodeWithText("node_load1").performClick()
        compose.onNodeWithText("Saved").performClick()
        compose.onNodeWithText("Services").performClick()

        val expected = listOf(ConsoleQuery("node_load1", Mode.GRAPH), ConsoleQuery("sum(up)", Mode.TABLE))
        assertEquals(expected.map(::ConsoleKey), opened)
    }

    @Test
    fun `a log query opens in the screen of the logs`() {
        runBlocking { environment.runLogs("{}") }
        show()
        compose.onNodeWithText("{}").performClick()

        assertEquals(listOf("{}") to emptyList<NavKey>(), logs to opened)
    }

    @Test
    fun `a log query for numbers opens in the console`() {
        runBlocking { environment.run("vector(1)", Mode.GRAPH, language = QueryLanguage.LOGQL) }
        show()
        compose.onNodeWithText("Graph · LogQL", substring = true).assertIsDisplayed()
        compose.onNodeWithText("vector(1)").performClick()

        val numbers = ConsoleQuery("vector(1)", Mode.GRAPH, language = QueryLanguage.LOGQL)
        assertEquals(listOf(ConsoleKey(numbers)), opened)
    }

    @Test
    fun `a swipe deletes a query, and after undo it is there again and can be swiped again`() {
        show()
        repeat(2) { swipeAndUndo("up") }
        assertEquals(List(2) { HapticFeedbackType.Confirm }, haptics.felt)
        compose.onNodeWithText("up").performClick()

        assertEquals(1, opened.size)
    }

    @Test
    fun `the first query of a long list is visible again after undo`() {
        runBlocking { repeat(30) { environment.run("q$it") } }
        show()
        val before = compose.onNodeWithText("node_load1").getUnclippedBoundsInRoot()
        swipeAndUndo("node_load1")

        assertEquals(before, compose.onNodeWithText("node_load1").getUnclippedBoundsInRoot())
    }

    @Test
    fun `a swipe to the end deletes nothing`() {
        show()
        compose.onNodeWithText("up").performTouchInput { swipeRight() }

        compose.onNodeWithText("up").assertIsDisplayed()
    }

    @Test
    fun `TalkBack has an action that deletes a query`() {
        show()
        compose.onNodeWithText("Saved").performClick()
        val row = compose.onNodeWithText("Services").fetchSemanticsNode()
        val delete = row.config[SemanticsActions.CustomActions].single()
        assertEquals("Delete", delete.label)
        compose.runOnIdle { delete.action() }

        compose.onAllNodesWithText("Services").assertCountEquals(0)
        compose.onNodeWithText("No saved queries").assertIsDisplayed()
    }

    @Test
    fun `asks before it deletes the history`() {
        show()
        compose.onNodeWithContentDescription(CLEAR).performClick()
        compose.onNodeWithText("all queries of this profile, PromQL and LogQL", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("up").assertIsDisplayed()

        compose.onNodeWithContentDescription(CLEAR).performClick()
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText("No queries yet").assertIsDisplayed()
        compose.onAllNodesWithContentDescription(CLEAR).assertCountEquals(0)
    }

    @Test
    fun `the saved queries have no button that deletes the history`() {
        show()
        compose.onNodeWithText("Saved").performClick()

        compose.onAllNodesWithContentDescription(CLEAR).assertCountEquals(0)
    }

    @Test
    fun `the chosen list survives a restart of the screen`() {
        show()
        compose.onNodeWithText("Saved").performClick()
        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText("Saved").assertIsOn()
        compose.onNodeWithText("Services").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w900dp-h800dp")
    fun `a wide window shows both lists`() {
        show()
        compose.onNodeWithText("up").assertIsDisplayed()
        compose.onNodeWithText("Services").assertIsDisplayed()
        compose.onNodeWithContentDescription(CLEAR).assertIsDisplayed()
    }

    @Test
    fun `a full phone says why the query is still there`() {
        show()
        environment.store.error = StackError.StorageFailed
        repeat(2) {
            compose.onNodeWithText("up").performTouchInput { swipeLeft() }
            compose.waitForIdle()

            compose.onNodeWithText("Not deleted", substring = true).assertIsDisplayed()
            compose.onNodeWithText("up").assertIsDisplayed()
        }
        compose.onAllNodesWithText("Undo").assertCountEquals(0)
    }

    private fun swipeAndUndo(expression: String) {
        compose.onNodeWithText(expression).performTouchInput { swipeLeft() }
        compose.onAllNodesWithText(expression).assertCountEquals(0)

        compose.onNodeWithText("Undo").performClick()
        compose.onNodeWithText(expression).assertIsDisplayed()
        compose.onAllNodesWithText("Undo").assertCountEquals(0)
    }

    @Test
    fun `without a session there is only the way to the login`() {
        isSignedOut = true
        show()
        compose.onNodeWithText("Saved").assertDoesNotExist()
        compose.onNodeWithText("Sign in").performClick()

        assertEquals(1, signIns)
    }

    private fun show() {
        runBlocking {
            environment.run("up")
            environment.run("node_load1", Mode.GRAPH)
            environment.save(name = "Services", expression = "sum(up)")
        }
        val viewModel = environment.open()
        restoration.setContent {
            Themed(haptics = haptics) {
                QueryLogRoute(
                    navigator = navigator,
                    onOpenLogs = { logs += it },
                    onSignIn = { signIns++ },
                    isSignedOut = isSignedOut,
                    viewModel = viewModel,
                )
            }
        }
        compose.waitForIdle()
    }
}
