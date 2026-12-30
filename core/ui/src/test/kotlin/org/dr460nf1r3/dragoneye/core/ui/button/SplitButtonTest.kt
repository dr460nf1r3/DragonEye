package org.dr460nf1r3.dragoneye.core.ui.button

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.height
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
class SplitButtonTest {
    @get:Rule
    val compose = createComposeRule()
    private val calls = mutableListOf<String>()
    private val menu = Menu(listOf("1 hour", "4 hours").map { Menu.Entry(it, onClick = { calls += it }) })

    @Test
    fun `the text acts at once and the arrow opens the menu`() {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                SplitButton(
                    text = "Silence",
                    onClick = { calls += "Silence" },
                    menu = menu,
                    menuDescription = "Periods",
                )
            }
        }
        compose.onNodeWithText("Silence").performClick()
        compose.onNodeWithText("4 hours").assertDoesNotExist()
        compose.onNodeWithContentDescription("Periods").performClick()
        compose.onNodeWithText("4 hours").assertIsDisplayed().performClick()

        assertEquals(listOf("Silence", "4 hours"), calls)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(fontScale = 2f)
    fun `with a large font it is as high as a button next to it`() {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                ChipRow {
                    SecondButton("Extend", onClick = {})
                    SplitButton(text = "Silence", onClick = {}, menu = menu, menuDescription = "Periods")
                }
            }
        }

        val (button, split) = listOf("Extend", "Silence").map { compose.onNodeWithText(it).getUnclippedBoundsInRoot() }
        assertEquals(button.height, split.height)
    }

    @Test
    fun `on a toolbar the action works while the menu is off and says why`() {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                BarSplitButton(
                    icon = R.drawable.ui_history,
                    description = "Refresh",
                    onClick = { calls += "Refresh" },
                    choice =
                        BarChoice(
                            name = "Interval",
                            value = "30s",
                            menu = menu,
                            state = "30s, not in a snapshot",
                            isEnabled = false,
                        ),
                )
            }
        }
        compose.onNodeWithContentDescription("Refresh").performClick()
        compose
            .onNode(hasContentDescription("Interval") and hasStateDescription("30s, not in a snapshot"))
            .assertIsNotEnabled()

        assertEquals(listOf("Refresh"), calls)
    }
}
