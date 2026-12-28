package org.dr460nf1r3.dragoneye.feature.notifications.matcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.dr460nf1r3.dragoneye.core.alerts.AlertScope
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.ui.matcher.Matchers
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class MatcherSectionTest {
    @get:Rule
    val compose = createComposeRule()

    private val restoration = StateRestorationTester(compose)
    private val saved = mutableListOf<List<LabelMatcher>>()
    private var matchers by mutableStateOf(emptyList<LabelMatcher>())
    private var limits by mutableStateOf<AlertScope?>(null)

    /** Half of a matcher would hide alerts, and Android can end the app before it is complete. */
    @Test
    fun `a matcher is only saved when it is complete`() {
        show()
        compose.onNodeWithText("All alerts").performClick()
        tap("Add matcher")
        tap("Save")
        compose.onNodeWithText("Enter the name of a label").assertIsDisplayed()

        compose.onNodeWithText("Label").performTextInput("team")
        compose.onNodeWithText("Value").performTextInput("db")
        assertEquals(emptyList<Any>(), saved)
        restoration.emulateSavedInstanceStateRestore()
        tap("Save")

        assertEquals(listOf(listOf(LabelMatcher(name = "team", value = "db"))), saved)
        compose.onNode(isDialog()).assertDoesNotExist()
        compose.onNodeWithText("team=\"db\"").assertIsDisplayed()
    }

    @Test
    fun `without a matcher each alert comes again`() {
        matchers = listOf(LabelMatcher(name = "team", value = "db"))
        show()
        compose.onNodeWithText("team=\"db\"").performClick()
        compose.onNodeWithContentDescription("Remove matcher team").performClick()
        tap("Save")

        assertEquals(listOf(emptyList<LabelMatcher>()), saved)
        compose.onNodeWithText("All alerts").assertIsDisplayed()
    }

    /** The relay would refuse the whole registration with it, and the phone would then get no alert. */
    @Test
    fun `a list that the relay refuses is not saved`() {
        matchers =
            List(size = 6) {
                LabelMatcher(name = "team", value = "x{1000}", operation = LabelMatcher.Operation.MATCHES)
            }
        show()
        compose.onNodeWithText("team=~", substring = true).performClick()
        tap("Save")

        compose.onNodeWithText("The relay does not accept", substring = true).performScrollTo().assertIsDisplayed()
        assertEquals(emptyList<Any>(), saved)
    }

    @Test
    fun `the limits of the operator are visible`() {
        show()
        limits = AlertScope.EVERYTHING
        compose.onNodeWithText("The operator", substring = true).assertDoesNotExist()

        val database = listOf(LabelMatcher(name = "team", value = "db"), LabelMatcher(name = "site", value = "home"))
        limits = AlertScope(listOf(database, listOf(LabelMatcher(name = "team", value = "web"))))
        compose
            .onNodeWithText("""team="db", site="home"${"\n"}or team="web"""", substring = true)
            .assertIsDisplayed()

        limits = AlertScope(emptyList())
        compose.onNodeWithText("sends you no alerts", substring = true).assertIsDisplayed()
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    private fun show() =
        restoration.setContent {
            Themed {
                MatcherSection(
                    matchers = Matchers(matchers),
                    limits = limits,
                    onChange = { changed ->
                        saved += changed
                        matchers = changed
                    },
                )
            }
        }
}
