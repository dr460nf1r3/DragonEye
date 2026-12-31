package org.dr460nf1r3.dragoneye.core.queryview

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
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
class SaveQuestionTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a name that is in use needs a second tap`() {
        val events = mutableListOf<String>()
        compose.setContent {
            Themed {
                SaveQuestion(KeptState(setOf("Errors")), onSave = { events += it }, onClose = { events += "closed" })
            }
        }
        compose.onNode(hasSetTextAction()).performTextInput(" Errors")
        compose.onNodeWithText("Save").performClick()
        assertEquals(emptyList<String>(), events)

        compose.onNodeWithText("Replace").performClick()

        assertEquals(listOf("closed", "Errors"), events)
    }
}
