package org.dr460nf1r3.dragoneye.core.ui.dialog

import androidx.activity.ComponentDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
class QuestionDialogTest {
    @get:Rule
    val compose = createComposeRule()

    private val answers = mutableListOf<String>()

    @Test
    fun `the gesture for back does not delete`() {
        show { Deletion(onConfirm = { answers += "delete" }, onDismiss = { answers += "keep" }) }

        compose.runOnIdle {
            (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        }
        compose.waitForIdle()

        assertEquals(listOf("keep"), answers)
    }

    @Test
    fun `each button gives its own answer`() {
        show { Deletion(onConfirm = { answers += "delete" }, onDismiss = { answers += "keep" }) }

        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Delete").performClick()

        assertEquals(listOf("keep", "delete"), answers)
    }

    @Test
    fun `an answer that is not complete cannot be confirmed`() {
        var isComplete by mutableStateOf(false)
        show {
            QuestionDialog(
                title = "Save the query",
                confirmLabel = "Save",
                onConfirm = { answers += "save" },
                onDismiss = {},
                isConfirmEnabled = isComplete,
            ) {}
        }
        compose.onNodeWithText("Save").assertIsNotEnabled()

        compose.runOnIdle { isComplete = true }

        compose.onNodeWithText("Save").assertIsEnabled().performClick()
        assertEquals(listOf("save"), answers)
    }

    private fun show(content: @Composable () -> Unit) {
        compose.setContent { Themed(content = content) }
    }
}
