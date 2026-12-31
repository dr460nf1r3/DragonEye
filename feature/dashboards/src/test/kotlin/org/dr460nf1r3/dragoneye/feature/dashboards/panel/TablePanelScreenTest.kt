package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.feature.dashboards.LAST_3_HOURS
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.STORAGE
import org.dr460nf1r3.dragoneye.feature.dashboards.STORAGE_CONTENT
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val QUERY = PanelExpression(refId = "A", expression = "up", isGraph = false, window = LAST_3_HOURS)
private const val FILTER = "Filter the table"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class TablePanelScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val restoration = StateRestorationTester(compose)
    private var isOpen by mutableStateOf(true)

    @Test
    fun `the button of the bar opens the filters`() {
        show(STORAGE_CONTENT)
        compose.onNodeWithContentDescription(FILTER).performClick()

        compose.onNodeWithText("Search in all columns").assertIsDisplayed()
    }

    @Test
    fun `the filters are in the menu if the bar has two buttons`() {
        show(STORAGE_CONTENT.copy(queries = listOf(QUERY)))
        compose.onNodeWithContentDescription(FILTER).assertDoesNotExist()
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText(FILTER).performClick()

        compose.onNodeWithText("Search in all columns").assertIsDisplayed()
    }

    @Test
    fun `only a table has filters, and a text has nothing to share`() {
        val text = PanelContent.Text(PanelContent.Text.Format.HTML, "Text")
        show(STORAGE_CONTENT.copy(panel = STORAGE.copy(content = text)))

        compose.onNodeWithContentDescription(FILTER).assertDoesNotExist()
        compose.onNodeWithContentDescription("More").assertDoesNotExist()
    }

    @Test
    fun `the order stays after a rotation and ends with the panel`() {
        show(STORAGE_CONTENT)
        compose.onNodeWithText("Server").performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNode(hasText("Server") and hasStateDescription("Sorted ascending")).assertIsDisplayed()

        isOpen = false
        compose.waitForIdle()
        isOpen = true

        compose.onNode(hasText("Server") and hasStateDescription("Not sorted")).assertIsDisplayed()
    }

    private fun show(state: FullScreenPanelState.Content) =
        restoration.setContent {
            Themed { AtTime(NOW) { if (isOpen) FullScreenPanelScreen(state, onAction = {}) } }
        }
}
