package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.ui.layout.LocalAssistant
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.isCut
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w320dp-h640dp-xhdpi", fontScale = 2f)
class ConsoleBarTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `with the largest font the user saves the query from the menu`() {
        show("up")
        assertFalse("The title is cut", compose.isCut("Query"))
        compose.onNodeWithContentDescription("Assistant").assertIsDisplayed()

        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Save the query").performClick()

        compose.onNode(hasSetTextAction() and hasText("Name")).assertIsDisplayed()
    }

    @Test
    fun `an empty query cannot be saved from the menu`() {
        show("")

        compose.onNodeWithContentDescription("More").performClick()

        compose.onNodeWithText("Save the query").assertIsNotEnabled()
    }

    @Test
    @Config(qualifiers = PHONE, fontScale = 1f)
    fun `with the normal font the icons are in the bar`() {
        show("up")

        listOf("Save the query", "Assistant").forEach {
            compose.onNodeWithContentDescription(it).assertIsDisplayed()
        }
    }

    private fun show(expression: String) {
        val period = TimeRange(start = Instant.EPOCH, end = Instant.EPOCH.plusSeconds(3600))
        compose.setContent {
            Themed {
                CompositionLocalProvider(LocalAssistant provides {}) {
                    ConsoleScreen(
                        state = ConsoleState.Open(ConsoleQuery(expression), period),
                        text = rememberTextFieldState(expression),
                        zone = ZoneOffset.UTC,
                        actions = ConsoleActions(onBack = {}),
                    )
                }
            }
        }
    }
}
