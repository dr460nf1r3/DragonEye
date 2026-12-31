package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.STORAGE_CONTENT
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val SERVERS = listOf("web-1", "web-2", "db-1")

/** A table in full screen, and the sheet with its filters. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class TablePanelScreenScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun chosenRows() = chosenRows("Panel_table_chosen")

    @Test
    fun chosenRowsLight() = chosenRows("Panel_table_chosen_light")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun filters() = filters("Panel_table_filter")

    @Test
    fun filtersLight() = filters("Panel_table_filter_light")

    @Test
    @Config(qualifiers = GERMAN + PHONE, fontScale = 2f)
    fun filtersGerman() {
        show()
        press("Tabelle filtern")
        compose.windowPicture("Panel_table_filter_german_large_font")
    }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun values() = values("Panel_table_values")

    @Test
    fun valuesLight() = values("Panel_table_values_light")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun withoutMatch() = withoutMatch("Panel_table_no_match")

    @Test
    fun withoutMatchLight() = withoutMatch("Panel_table_no_match_light")

    private fun chosenRows(name: String) {
        show()
        repeat(2) { click("Used") }
        chooseServers()
        press("Close")
        compose.windowPicture(name)
    }

    private fun filters(name: String) {
        show()
        repeat(2) { click("Used") }
        chooseServers()
        press("Close")
        press("Filter the table")
        compose.windowPicture(name)
    }

    private fun values(name: String) {
        show()
        chooseServers()
        compose.windowPicture(name)
    }

    private fun withoutMatch(name: String) {
        show()
        press("Filter the table")
        compose.onNodeWithText("Search in all columns").performTextInput("mail")
        press("Close")
        compose.windowPicture(name)
    }

    private fun chooseServers() {
        press("Filter the table")
        compose.onNode(hasText("Server") and hasText("All")).performSemanticsAction(SemanticsActions.OnClick)
        SERVERS.forEach {
            compose.onNode(hasText(it) and isToggleable()).performSemanticsAction(SemanticsActions.OnClick)
        }
    }

    private fun press(description: String) {
        compose.onNodeWithContentDescription(description).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun click(title: String) {
        compose.onNode(hasText(title) and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun show() =
        compose.setContent {
            Themed { AtTime(NOW) { FullScreenPanelScreen(STORAGE_CONTENT, onAction = {}) } }
        }
}
