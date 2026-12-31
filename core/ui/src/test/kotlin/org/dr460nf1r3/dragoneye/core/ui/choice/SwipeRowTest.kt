package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SwipeRowTest {
    @get:Rule
    val compose = createComposeRule()

    private val done = mutableListOf<String>()

    @Test
    fun `a swipe to the end does its own action`() {
        show(hasEndAction = true)
        compose.onNodeWithText(ALERT).performTouchInput { swipeRight() }
        compose.waitForIdle()
        assertEquals(listOf(ACKNOWLEDGE), done)
    }

    @Test
    fun `a swipe to the start does its own action`() {
        show(hasEndAction = true)
        compose.onNodeWithText(ALERT).performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertEquals(listOf(SILENCE), done)
    }

    @Test
    fun `a direction without an action does nothing`() {
        show(hasEndAction = false)
        compose.onNodeWithText(ALERT).performTouchInput { swipeRight() }
        compose.waitForIdle()
        assertEquals(emptyList<String>(), done)
        compose.onNodeWithText(ALERT).assertIsDisplayed()
    }

    @Test
    fun `TalkBack has the same actions`() {
        show(hasEndAction = true)
        val actions =
            compose.onNodeWithText(ALERT).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf(ACKNOWLEDGE, SILENCE), actions.map { it.label })
        compose.runOnIdle { assertTrue(actions.all { it.action() }) }
        assertEquals(listOf(ACKNOWLEDGE, SILENCE), done)
    }

    @Test
    fun `a disabled row has no action for TalkBack either`() {
        show(hasEndAction = true, isEnabled = false)
        compose.onNodeWithText(ALERT).performTouchInput { swipeRight() }
        compose.waitForIdle()

        val actions = compose.onNodeWithText(ALERT).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(emptyList<Any>(), actions)
        assertEquals(emptyList<String>(), done)
    }

    private fun show(
        hasEndAction: Boolean,
        isEnabled: Boolean = true,
    ) = compose.setContent {
        DragonEyeTheme(isMotionRemoved = true) {
            SwipeSample(hasEndAction = hasEndAction, isEnabled = isEnabled, onSwipe = done::add)
        }
    }
}
