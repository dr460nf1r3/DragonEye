package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SelectionTest {
    @get:Rule
    val compose = createComposeRule()

    private var selected by mutableStateOf(emptySet<Int>())
    private val opened = mutableListOf<Int>()

    @Test
    fun `a tap opens a row until one is selected`() {
        show()
        compose.onNodeWithText("web-0").performClick()
        assertEquals(listOf(0), opened)

        compose.onNodeWithText("web-1").performTouchInput { longClick() }
        compose.onNodeWithText("web-1").assertIsOn()
        compose
            .onNodeWithText("web-0")
            .assertIsOff()
            .performClick()
            .assertIsOn()

        assertEquals(listOf(0), opened)
        assertEquals(setOf(0, 1), selected)
    }

    @Test
    fun `the long touch only has a name as long as it is the way to select`() {
        show()
        assertEquals("Select", longTouch())

        selected = setOf(1)
        compose.waitForIdle()
        assertNull(longTouch())
    }

    @Test
    fun `the bar selects all rows one time and ends the selection`() {
        selected = setOf(1)
        show()
        compose.onNodeWithText("Select all").performClick().assertIsNotEnabled()
        assertEquals(3, selected.size)

        compose.onNodeWithContentDescription("Close").performClick()
        assertTrue(selected.isEmpty())
    }

    private fun longTouch(): String? =
        compose
            .onNodeWithText("web-0")
            .fetchSemanticsNode()
            .config[SemanticsActions.OnLongClick]
            .label

    private fun show() =
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                SelectionSample(isSelected = { it in selected }, onSelect = { selected = it }, onOpen = opened::add)
            }
        }
}
