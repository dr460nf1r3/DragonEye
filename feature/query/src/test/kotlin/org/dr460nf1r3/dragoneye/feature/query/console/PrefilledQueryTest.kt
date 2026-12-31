package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.model.FormOrigin
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.ui.navigation.Prefill
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleLinks
import org.dr460nf1r3.dragoneye.testing.fakes.FakePrefilledWrites.End
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val ORIGIN = FormOrigin("card")
private val GRAPH = ConsoleQuery("up == 0", ConsoleQuery.Mode.GRAPH)

/** The console with a query and its name from another screen. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class PrefilledQueryTest {
    @get:Rule
    val compose = createComposeRule()

    private val environment = ConsoleEnvironment()
    private val ends = environment.prefilled.ends

    @Test
    fun `the question has the name, and its place learns of the save`() {
        show(GRAPH)
        nameField().assertTextContains("Down")
        assertEquals(emptyList<End>(), ends)

        nameField().performTextReplacement("Down now")
        tap("Save")

        val expected = QueryLog.Saved(name = "Down now", expression = "up == 0", mode = ConsoleQuery.Mode.GRAPH)
        assertEquals(listOf(expected), saved())
        assertEquals(listOf(End(ORIGIN, isSaved = true)), ends)
    }

    @Test
    fun `a name that is in use needs the second tap`() {
        val before = QueryLog.Saved(name = "Down", expression = "up", mode = ConsoleQuery.Mode.TABLE)
        runBlocking { environment.save(before) }
        show(GRAPH)

        tap("Save")
        assertEquals(listOf(before) to emptyList<End>(), saved() to ends)
        tap("Replace")

        assertEquals(listOf("up == 0"), saved().map { it.expression })
        assertEquals(listOf(End(ORIGIN, isSaved = true)), ends)
    }

    @Test
    fun `a query of log lines keeps its kind`() {
        val query = ConsoleQuery("""{app="web"}""", language = QueryLanguage.LOGQL)
        show(query)

        tap("Save")

        val expected =
            QueryLog.Saved(name = "Down", expression = query.expression, mode = null, language = QueryLanguage.LOGQL)
        assertEquals(listOf(expected), saved())
    }

    @Test
    fun `a full phone is no save for the place of the query`() {
        show(GRAPH)
        environment.logs.error = StackError.StorageFailed

        tap("Save")

        assertEquals(listOf(End(ORIGIN, error = StackError.StorageFailed)), ends)
    }

    @Test
    fun `a query that its place saved before is not saved again, and the console says why`() {
        environment.prefilled.isSentBefore = true
        show(GRAPH)

        tap("Save")

        compose.onNodeWithText("Not saved. This change is on its way", substring = true).assertExists()
        assertEquals(emptyList<QueryLog.Saved>(), saved())
    }

    @Test
    fun `a closed question saves nothing, and a tap asks again`() {
        show(GRAPH)
        tap("Cancel")
        nameField().assertDoesNotExist()
        assertEquals(emptyList<QueryLog.Saved>() to emptyList<End>(), saved() to ends)

        compose.onNodeWithContentDescription("Save the query").performClick()

        nameField().assertTextContains("Down")
    }

    private fun tap(button: String) {
        compose.onNodeWithText(button).performClick()
        compose.waitForIdle()
    }

    private fun nameField() = compose.onNode(hasSetTextAction() and hasText("Name"))

    private fun saved() = runBlocking { environment.logs.log(SAMPLE_PROFILE.id).first() }.saved

    private fun show(query: ConsoleQuery) {
        val prefill = Prefill("Down", ORIGIN)
        val viewModel = environment.open(query, prefill = prefill)
        compose.setContent {
            Themed {
                ConsoleRoute(
                    key = ConsoleKey(query, prefill),
                    onBack = {},
                    links = ConsoleLinks(),
                    isSignedOut = false,
                    viewModel = viewModel,
                )
            }
        }
        compose.waitForIdle()
    }
}
