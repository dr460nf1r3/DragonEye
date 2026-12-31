package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.dr460nf1r3.dragoneye.core.look.Severity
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

    @Test
    fun `only the chosen entry of a choice is selected`() {
        open(Menu(entries(count = 3, chosen = 1)))

        compose.onNodeWithText("Entry 1").assertIsSelected()
        compose.onNodeWithText("Entry 0").assertIsNotSelected()
    }

    @Test
    fun `an entry is read with its second line`() {
        open(Menu(listOf(Menu.Entry(label = "Work", onClick = {}, isChosen = false, detail = "Signed out"))))

        compose.onNode(hasText("Work") and hasText("Signed out")).assertIsDisplayed()
    }

    @Test
    fun `an entry that does nothing is a text and no button`() {
        open(Menu(listOf(Menu.Entry(label = "Tokens", onClick = null, detail = "3 sent"))))

        compose
            .onNode(hasText("Tokens") and hasText("3 sent"))
            .assertIsDisplayed()
            .assertHasNoClickAction()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
    }

    @Test
    fun `a menu for several choices stays open`() {
        open(Menu(listOf(entries(count = 3, chosen = 1)), isMulti = true))
        compose.onNodeWithText("Entry 0").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Entry 2").assertIsDisplayed()
    }

    @Test
    fun `a menu that is higher than the window scrolls to its last entry`() {
        open(Menu(entries(count = 40, chosen = 0)))

        compose.onNodeWithText("Entry 39").performScrollTo().assertIsDisplayed()
    }

    private fun open(menu: Menu) {
        compose.setContent { DragonEyeTheme(isMotionRemoved = true) { OverflowMenu(menu) } }
        compose.onNodeWithContentDescription("More").performClick()
    }

    private fun entries(
        count: Int,
        chosen: Int,
    ) = List(count) { Menu.Entry("Entry $it", onClick = {}, isChosen = it == chosen) }
}
