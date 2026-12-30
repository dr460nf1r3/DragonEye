package org.dr460nf1r3.dragoneye.core.ui.button

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import org.dr460nf1r3.dragoneye.core.ui.layout.VisibleSizes
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val LONG = "Stummschalten bis 30. September 2026, 12:45"
private const val BUTTON = "button"
private val LINE = 320.dp

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class MainButtonTest {
    @get:Rule
    val compose = createComposeRule()
    private var taps = 0

    @Test
    @Config(fontScale = 0.85f)
    fun `the button fills the line and is 56 dp high also in a small font`() {
        show("Save")

        assertEquals(LINE to 56.dp, button().width to button().height)
    }

    @Test
    @Config(fontScale = 2f)
    fun `a long text wraps inside the button`() {
        show(LONG)

        val text = compose.onNodeWithText(LONG, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("The button does not grow: ${button()}", button().height > 56.dp)
        assertTrue("$text leaves ${button()}", text.top >= button().top && text.bottom <= button().bottom)
    }

    @Test
    fun `a button that is off does nothing`() {
        show("Save", isEnabled = false)
        compose.onNodeWithTag(BUTTON).performClick()

        assertEquals(0, taps)
    }

    private fun show(
        text: String,
        isEnabled: Boolean = true,
    ) = compose.setContent {
        DragonEyeTheme(isMotionRemoved = true) {
            VisibleSizes {
                Box(Modifier.width(LINE)) {
                    MainButton(
                        text = text,
                        onClick = { taps++ },
                        modifier = Modifier.testTag(BUTTON),
                        isEnabled = isEnabled,
                    )
                }
            }
        }
    }

    private fun button(): DpRect = compose.onNodeWithTag(BUTTON).getUnclippedBoundsInRoot()
}
