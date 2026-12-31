package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.ui.layout.LocalAssistant
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.assertTouchTargets
import org.dr460nf1r3.dragoneye.testing.screens.isCut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val TITLE = "CPU usage"
private val ICONS = listOf("Description of the panel", "Open in the query console")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class PanelBarSpaceTest {
    @get:Rule
    val compose = createComposeRule()

    private val opened = mutableListOf<PanelExpression>()

    @Test
    @Config(fontScale = 2f)
    fun `with the largest font the title is complete and the actions are in the menu`() {
        show()

        assertFalse("The title is cut", compose.isCut(TITLE))
        compose.onNodeWithContentDescription("Assistant").assertIsDisplayed()
        ICONS.forEach { compose.onNodeWithContentDescription(it).assertDoesNotExist() }
        compose.assertTouchTargets()

        compose.onNodeWithContentDescription("More").performClick()
        (ICONS + listOf("Refresh", "Show logs", "Share")).forEach { compose.onNodeWithText(it).assertExists() }
        compose.onNodeWithText("Open in the query console").performClick()

        val query = OPEN_PANEL.queries.single()
        assertEquals(listOf(query), opened)
    }

    @Test
    @Config(fontScale = 2f)
    fun `the description opens from the menu too`() {
        show()

        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Description of the panel").performClick()

        compose.onNodeWithText("Busy time").assertIsDisplayed()
    }

    @Test
    @Config(fontScale = 2f)
    fun `the menu has each of several queries`() {
        val memory = OPEN_PANEL.queries.single().copy(refId = "B", expression = "node_memory")
        show(OPEN_PANEL.copy(queries = OPEN_PANEL.queries + memory))

        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("B: node_memory").performClick()

        assertEquals(listOf(memory), opened)
    }

    @Test
    fun `with the normal font the icons stay`() {
        show()

        ICONS.forEach { compose.onNodeWithContentDescription(it).assertIsDisplayed() }
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Refresh").assertIsDisplayed()
        ICONS.forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }

    private fun show(state: FullScreenPanelState.Content = OPEN_PANEL) {
        val shown = state.copy(panel = state.panel.copy(title = TITLE))
        compose.setContent {
            Themed {
                CompositionLocalProvider(LocalAssistant provides {}) {
                    AtTime(NOW) { FullScreenPanelScreen(shown, onAction = ::remember) }
                }
            }
        }
    }

    private fun remember(action: FullScreenPanelAction) {
        if (action is FullScreenPanelAction.OpenQuery) opened += action.query
    }
}
