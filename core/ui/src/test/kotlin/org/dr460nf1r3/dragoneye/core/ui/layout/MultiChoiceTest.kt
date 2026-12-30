package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val STATES = listOf("Active", "Silenced", "Inhibited")
private val LINE = 368.dp

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp")
class MultiChoiceTest {
    @get:Rule
    val compose = createComposeRule()

    private var chosen by mutableStateOf(setOf("Active"))

    @Test
    fun `each button is on or off for itself`() {
        show()

        compose.onNodeWithText("Silenced").performClick()
        compose.onNodeWithText("Active").assertIsOn()
        compose.onNodeWithText("Silenced").assertIsOn()

        compose.onNodeWithText("Active").performClick()
        compose.onNodeWithText("Active").assertIsOff()
    }

    @Test
    fun `TalkBack reads the long name of a short label`() {
        show(description = { "The state $it" })

        compose.onNodeWithContentDescription("The state Active").assertIsOn()
    }

    @Test
    fun `filled buttons share the line`() {
        show(isFilled = true)

        val places = places()
        assertEquals("$places", 1, places.map { it.top }.distinct().size)
        assertEquals(LINE.value, (places.last().right - places.first().left).value, 1f)
        places.forEach { assertEquals(places.first().width.value, it.width.value, 1f) }
    }

    @Test
    @Config(fontScale = 2f)
    fun `with a large font filled buttons wrap, so none is in a menu`() {
        show(isFilled = true)

        val places = places()
        assertTrue("$places", places.map { it.top }.distinct().size > 1)
        assertTrue("$places", places.all { it.right <= LINE })
    }

    private fun places(): List<DpRect> = STATES.map { compose.onNodeWithText(it).getUnclippedBoundsInRoot() }

    private fun show(
        isFilled: Boolean = false,
        description: ((String) -> String)? = null,
    ) {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                MultiChoice(
                    options = STATES,
                    isChosen = chosen::contains,
                    onToggle = { chosen = if (it in chosen) chosen - it else chosen + it },
                    modifier = Modifier.width(LINE),
                    isFilled = isFilled,
                    description = description,
                ) { it }
            }
        }
    }
}
