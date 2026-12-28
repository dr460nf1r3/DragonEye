package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MenuButtonTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `an entry closes the menu, so it is not open after the way back`() {
        val opened = mutableListOf<String>()
        val entries = listOf("Rules", "Targets").map { Menu.Entry(it, onClick = { opened += it }) }
        compose.setContent { DragonEyeTheme(isMotionRemoved = true) { OverflowMenu(Menu(entries)) } }
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Rules").assertIsDisplayed()

        compose.onNodeWithText("Targets").performClick()
        compose.waitForIdle()

        assertEquals(listOf("Targets"), opened)
        compose.onNodeWithText("Rules").assertDoesNotExist()
    }

    @Test
    fun `the mark of an entry has words for TalkBack`() {
        val mark = Menu.Mark(Severity.WARNING, "Something is missing")
        val menu = Menu(listOf(Menu.Entry("Annotations", onClick = {}, mark = mark)))
        compose.setContent { DragonEyeTheme(isMotionRemoved = true) { OverflowMenu(menu) } }
        compose.onNodeWithContentDescription("More").performClick()

        compose.onNode(hasText("Annotations") and hasContentDescription("Something is missing")).assertIsDisplayed()
    }
}
