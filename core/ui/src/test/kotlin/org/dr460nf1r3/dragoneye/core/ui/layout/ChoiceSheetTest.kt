package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val LONG = "Benachrichtigungseinstellungen für alle Datenbankserver im Rechenzentrum"
private const val ROWS = 60

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class ChoiceSheetTest {
    @get:Rule
    val compose = createComposeRule()
    private var closed = 0

    @Test
    fun `the button closes the sheet`() {
        show("Interval")

        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()

        assertEquals(1, closed)
    }

    @Test
    fun `a long title ends before the buttons`() = assertTitleEnds("Close")

    @Test
    @Config(qualifiers = GERMAN + PHONE, fontScale = 2f)
    fun `a long title ends before the buttons in the largest font`() = assertTitleEnds("Schließen")

    @Test
    @Config(qualifiers = PHONE, fontScale = 2f)
    fun `the action is below a word that does not fit next to it`() {
        show("Datenbanken")

        val title = boundsOf("Datenbanken")
        val action = boundsOf("Reset")
        assertTrue("The action $action is not below $title", action.top >= title.bottom)
        assertTrue("The word is in several lines: $title", title.height < 60.dp)
    }

    @Test
    fun `the first line of the title is on the line of the button`() {
        show("Interval")

        val title = boundsOf("Interval")
        val button = compose.onNodeWithContentDescription("Close").getUnclippedBoundsInRoot()
        assertEquals(button.middle, title.middle, 1f)
    }

    @Test
    fun `the button stays with content that is higher than the window`() {
        show { onClose ->
            ChoiceForm("Interval", onClose) { repeat(ROWS) { Text("Row $it") } }
        }

        val button = compose.onNodeWithContentDescription("Close").getUnclippedBoundsInRoot()
        assertTrue("The button has no height", button.height > 0.dp)
        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()
        assertEquals(1, closed)
    }

    @Test
    fun `a page in a pane has no button`() {
        compose.setContent { Themed { ChoiceForm("Interval", onClose = null) { Text("Content") } } }

        compose.onNodeWithText("Interval").assertExists()
        compose.onNodeWithContentDescription("Close").assertDoesNotExist()
    }

    /** A field at the end of the page would be below the window. */
    @Test
    fun `a half open sheet shows the end of its page, also after a pull`() {
        compose.setContent {
            Themed {
                ChoiceSheet(onDismiss = { closed++ }, opensHalf = true) { onClose ->
                    ChoicePage("Chat", onClose) {
                        Spacer(Modifier.weight(1f))
                        Text("Field")
                    }
                }
            }
        }
        compose.waitForIdle()
        val window = compose.onNode(isDialog()).getUnclippedBoundsInRoot()
        assertTrue("The sheet is not half open", boundsOf("Chat").top > window.height / 3)
        val field = boundsOf("Field")
        assertTrue(
            "The field $field is below $window",
            field.bottom < window.bottom && field.top > boundsOf("Chat").bottom,
        )

        compose.onNodeWithText("Chat").performTouchInput { swipeUp(endY = -500f) }
        compose.waitForIdle()

        assertTrue("The sheet is not open", boundsOf("Chat").top < window.height / 6)
        assertEquals(field.bottom.value, boundsOf("Field").bottom.value, 1f)
        assertEquals(0, closed)
    }

    private fun assertTitleEnds(close: String) {
        show(LONG)

        val title = boundsOf(LONG)
        val action = boundsOf("Reset")
        val button = compose.onNodeWithContentDescription(close).getUnclippedBoundsInRoot()
        assertTrue("The title $title covers $action", title.right <= action.left)
        assertTrue("The action $action covers $button", action.right <= button.left)
        assertTrue("The title $title is not next to $button", title.top < button.bottom)
    }

    private fun show(title: String) =
        show { onClose ->
            ChoicePage(
                title = title,
                onClose = onClose,
                action = { TextButton(onClick = {}) { Text("Reset") } },
            ) { Text("Content") }
        }

    private fun show(page: @Composable (onClose: () -> Unit) -> Unit) {
        compose.setContent {
            Themed { ChoiceSheet(onDismiss = { closed++ }, content = page) }
        }
        compose.waitForIdle()
    }

    private fun boundsOf(text: String): DpRect = compose.onNodeWithText(text).getUnclippedBoundsInRoot()
}

private val DpRect.middle: Float get() = (top + bottom).value / 2
