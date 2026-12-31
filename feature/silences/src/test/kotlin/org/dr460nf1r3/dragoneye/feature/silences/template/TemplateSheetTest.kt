package org.dr460nf1r3.dragoneye.feature.silences.template

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.silences.REBOOT
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class TemplateSheetTest {
    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()
    private val actions =
        TemplateListActions(
            onCreate = { calls += "create" },
            onEdit = { calls += "edit ${it.name}" },
            onDelete = { calls += "delete ${it.name}" },
        )

    @Test
    fun `the menu changes a template, and deletes it after a question`() {
        show(TemplateListState(listOf(REBOOT)))

        choose("Edit")
        choose("Delete")
        assertEquals(listOf("edit Reboot web-1"), calls)
        compose.onNodeWithText("Delete this template?").assertIsDisplayed()
        compose.onNodeWithText("Delete").performClick()

        assertEquals(listOf("edit Reboot web-1", "delete Reboot web-1"), calls)
    }

    @Test
    fun `a refused deletion says so`() {
        show(TemplateListState(listOf(REBOOT), StackError.StorageFailed))

        compose.onNodeWithText("Template not deleted").assertIsDisplayed()
    }

    private fun choose(entry: String) {
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText(entry).performClick()
    }

    private fun show(state: TemplateListState) =
        compose.setContent { Themed { TemplateSheet(state, actions, onDismiss = {}) } }
}
