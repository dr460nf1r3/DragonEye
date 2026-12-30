package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleLinks
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val LOKI_PROFILE = SAMPLE_PROFILE.copy(lokiUid = "loki")
private val NUMBERS = ConsoleQuery("""rate({app="web"}[5m])""", language = QueryLanguage.LOGQL)

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class ConsoleLogqlScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val editor get() = compose.onNode(hasSetTextAction())
    private val openedLogs = mutableListOf<ConsoleQuery>()
    private var logins = 0

    @Test
    fun `the field follows the language, and the old result says its query`() {
        val environment = show(ConsoleQuery("up"))
        environment.answer(ready(CONSOLE_TABLE))
        compose.waitForIdle()
        compose.onNodeWithText("Last 1 hour").assertDoesNotExist()

        compose.onNodeWithText("LogQL").performClick()

        compose.onNodeWithContentDescription("LogQL query").assertIsDisplayed()
        compose.onNodeWithText("The result below is from: up").assertIsDisplayed()
        compose.onNodeWithText("Last 1 hour").assertIsDisplayed()
        compose.onNodeWithText("PromQL").performClick()
        editor.assertTextEquals("up")
        compose.onNodeWithText("The result below is from: up").assertDoesNotExist()
    }

    @Test
    fun `a query for lines leads to the logs`() {
        val lines = NUMBERS.copy(expression = """{app="web"}""", source = "other")
        show(lines)
        compose.onNodeWithText("Open in the logs").performClick()

        assertEquals(listOf(lines), openedLogs)
    }

    @Test
    fun `without a Loki data source the way back to PromQL is still there`() {
        show(NUMBERS, SAMPLE_PROFILE)
        editor.assertDoesNotExist()
        compose.onNodeWithText("Open the profile").performClick()
        assertEquals(1, logins)

        compose.onNodeWithText("PromQL").performClick()
        editor.assertIsDisplayed()
    }

    @Test
    fun `the note about a macro of Prometheus is only for LogQL`() {
        show(NUMBERS)
        editor.performTextReplacement($$"rate({app=\"web\"}[$__rate_interval])")
        compose.onNodeWithText("Loki does not know", substring = true).assertIsDisplayed()

        compose.onNodeWithText("PromQL").performClick()
        editor.performTextReplacement($$"rate(up[$__rate_interval])")
        compose.onNodeWithText("Loki does not know", substring = true).assertDoesNotExist()
    }

    @Test
    fun `an empty result says that no line matches`() {
        val environment = show(NUMBERS)
        environment.answer(ready())
        compose.waitForIdle()

        compose.onNodeWithText("No matching lines").assertIsDisplayed()
    }

    private fun show(
        query: ConsoleQuery,
        profile: Profile = LOKI_PROFILE,
    ): ConsoleEnvironment {
        val environment = ConsoleEnvironment(profile)
        val model = environment.open(query)
        compose.setContent {
            Themed {
                ConsoleRoute(
                    key = ConsoleKey(query),
                    onBack = {},
                    links = ConsoleLinks(CommonLinks(onSignIn = { logins++ }), onOpenLogs = { openedLogs += it }),
                    isSignedOut = false,
                    viewModel = model,
                )
            }
        }
        compose.waitForIdle()
        return environment
    }
}
