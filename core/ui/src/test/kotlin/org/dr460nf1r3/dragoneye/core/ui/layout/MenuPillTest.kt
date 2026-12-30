package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val BAR = "bar"
private const val TITLE = "Dashboards"
private const val LONG = "Monitoring of all servers in the second data centre"
private const val ACTION = "choose another profile"
private const val SMALL = "w360dp-h640dp-xhdpi"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w320dp-h640dp-xhdpi")
class MenuPillTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `TalkBack reads the whole text, that it is a button and what it does`() {
        show(LONG)

        val action = compose.onNodeWithText(LONG).fetchSemanticsNode().config[SemanticsActions.OnClick]
        compose
            .onNodeWithText(LONG)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        assertEquals(ACTION, action.label)
    }

    @Test
    fun `a tap opens the menu`() {
        show("Home")

        compose.onNodeWithText("Home").performClick()

        compose.onNodeWithText("Work").assertIsDisplayed()
    }

    @Test
    fun `a short text is in a button of at least 48 dp`() {
        show("A")

        val pill = compose.onNodeWithText("A").getUnclippedBoundsInRoot()
        assertTrue("The button is too small: $pill", pill.width >= 48.dp && pill.height >= 48.dp)
    }

    @Test
    @Config(qualifiers = SMALL)
    fun `a long text gives way to the title`() {
        show(LONG)

        assertEquals("the title is cut", false, isCut(TITLE))
        assertActionStays()
    }

    @Test
    @Config(qualifiers = "w400dp-h640dp-xhdpi")
    fun `a long text gives way to the title next to a back button`() {
        show(LONG, onBack = {})

        assertEquals("the title is cut", false, isCut(TITLE))
        assertActionStays()
    }

    @Test
    @Config(qualifiers = SMALL)
    fun `a usual name is complete next to the title`() {
        show("Homelab")

        assertEquals("a text is cut", emptyList<String>(), listOf(TITLE, "Homelab").filter(::isCut))
    }

    @Test
    @Config(qualifiers = "w900dp-h640dp-xhdpi")
    fun `a long text has a limit in a wide window`() {
        show(LONG)

        assertEquals(120f, textBounds().width.value, 1f)
    }

    @Test
    @Config(fontScale = 2f)
    fun `a part of the text and the action stay in the smallest window with the largest font`() {
        show(LONG)

        assertTrue("Nothing of the text is left", textBounds().width >= 47.dp)
        assertActionStays()
    }

    @Test
    fun `the menu ends below the end of the actions`() = assertMenuEnds(LayoutDirection.Ltr)

    @Test
    fun `the menu ends below the end of the actions from right to left`() = assertMenuEnds(LayoutDirection.Rtl)

    @Test
    @Config(qualifiers = "w900dp-h640dp-xhdpi")
    fun `the menu ends at the margin of its pane`() = assertMenuEnds(LayoutDirection.Ltr, pane = 400.dp)

    @Test
    @Config(qualifiers = "w900dp-h640dp-xhdpi")
    fun `the menu ends at the margin of its pane from right to left`() =
        assertMenuEnds(LayoutDirection.Rtl, pane = 400.dp)

    private fun assertMenuEnds(
        direction: LayoutDirection,
        pane: Dp? = null,
    ) {
        show("Homelab", direction, pane)
        compose.onNodeWithText("Homelab").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()

        val action = compose.onNodeWithContentDescription("Settings").fetchSemanticsNode()
        val menu = compose.onNode(isPopup()).fetchSemanticsNode()
        val inset = with(compose.density) { 4.dp.toPx() }
        if (direction == LayoutDirection.Ltr) {
            val end = action.positionOnScreen.x + action.size.width + inset
            assertEquals("the right edge", end, menu.positionOnScreen.x + menu.size.width, 1f)
        } else {
            assertEquals("the left edge", action.positionOnScreen.x - inset, menu.positionOnScreen.x, 1f)
        }
    }

    private fun assertActionStays() {
        val bar = compose.onNodeWithTag(BAR).getUnclippedBoundsInRoot()
        val pill = compose.onNodeWithText(LONG).getUnclippedBoundsInRoot()
        val action = compose.onNodeWithContentDescription("Settings").getUnclippedBoundsInRoot()
        assertTrue("The text is wider than 120 dp", textBounds().width <= 120.dp)
        assertTrue("The action $action is not next to $pill", action.isIn(bar) && pill.right <= action.left)
        assertEquals("the size of the action", 40.dp, action.width)
        assertTrue("The bar $bar cuts $pill", pill.isIn(bar))
    }

    private fun textBounds() = compose.onNodeWithText(LONG, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun isCut(text: String): Boolean {
        val results = mutableListOf<TextLayoutResult>()
        val node = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        val hasAnswer = compose.runOnIdle { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) }
        assertEquals("$text has no layout", true, hasAnswer)
        return results.single().isLineEllipsized(0)
    }

    private fun DpRect.isIn(outer: DpRect) =
        left >= outer.left && top >= outer.top && right <= outer.right && bottom <= outer.bottom

    private fun show(
        text: String,
        direction: LayoutDirection = LayoutDirection.Ltr,
        pane: Dp? = null,
        onBack: (() -> Unit)? = null,
    ) = compose.setContent {
        DragonEyeTheme(isMotionRemoved = true) {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                Column(if (pane == null) Modifier else Modifier.width(pane)) {
                    ScreenTopBar(
                        title = TITLE,
                        modifier = Modifier.testTag(BAR),
                        onBack = onBack,
                        menu = BarMenu(text, ACTION, Menu(listOf(Menu.Entry("Work", onClick = {})))),
                    ) {
                        IconButton(onClick = {}) { Icon(painterResource(R.drawable.ui_settings), "Settings") }
                    }
                }
            }
        }
    }
}
