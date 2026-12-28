package org.dr460nf1r3.dragoneye.core.queryview

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SaveButtonTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a name that is in use needs a second tap`() {
        val saved = mutableListOf<String>()
        compose.setContent {
            Themed { SaveButton(isEnabled = true, isKnown = { it == "Errors" }, onSave = saved::add) }
        }
        compose.onNodeWithContentDescription("Save the query").performClick()
        compose.onNode(hasSetTextAction()).performTextInput(" Errors")
        compose.onNodeWithText("Save").performClick()
        assertEquals(emptyList<String>(), saved)

        compose.onNodeWithText("Replace").performClick()

        assertEquals(listOf("Errors"), saved)
        compose.onAllNodesWithText("Replace").assertCountEquals(0)
    }
}
