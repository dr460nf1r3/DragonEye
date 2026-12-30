package org.dr460nf1r3.dragoneye.feature.logs.screen

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.feature.logs.LOGS_PROFILE
import org.dr460nf1r3.dragoneye.feature.logs.LogsEnvironment
import org.dr460nf1r3.dragoneye.feature.logs.NODE
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsKey
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsLinks
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val CARD = "This query gives numbers"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1200dp")
class NumbersLinkTest {
    @get:Rule
    val compose = createComposeRule()

    private val environment = LogsEnvironment()
    private val opened = mutableListOf<LogSearch>()

    @Test
    fun `a query for numbers leads to the console with its period and its data source, and does not run`() {
        val search = LogSearch("rate($NODE[5m])", TimeWindow(from = "now-6h", to = "now"), source = "other")
        show(search)
        compose.onNodeWithText("Open in the query console").performClick()

        assertEquals(listOf(search), opened)
        assertEquals(emptyList<String>(), environment.sent)
        assertEquals(0, runBlocking { environment.logs.log(LOGS_PROFILE.id).first() }.past.size)
    }

    @Test
    fun `the lines from before come back with another text`() {
        show(LogSearch("$NODE | json"))
        compose.onNodeWithText("line 0", substring = true).assertIsDisplayed()
        write("rate($NODE[5m])")
        compose.onNodeWithText("Run").performClick()
        compose.onNodeWithText(CARD).assertIsDisplayed()

        write("rate($NODE[5m")

        compose.onNodeWithText(CARD).assertDoesNotExist()
        compose.onNodeWithText("line 0", substring = true).assertIsDisplayed()
    }

    private fun write(text: String) {
        compose.onNode(hasSetTextAction()).performTextReplacement(text)
        compose.waitForIdle()
    }

    private fun show(link: LogSearch) {
        val model = environment.open(link)
        compose.setContent {
            Themed {
                LogsRoute(
                    key = LogsKey(link),
                    onBack = {},
                    links = LogsLinks(onOpenNumbers = { opened += it }),
                    isSignedOut = false,
                    viewModel = model,
                )
            }
        }
        compose.waitForIdle()
    }
}
