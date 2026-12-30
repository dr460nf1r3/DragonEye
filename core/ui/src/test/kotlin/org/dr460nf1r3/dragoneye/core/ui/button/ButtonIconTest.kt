package org.dr460nf1r3.dragoneye.core.ui.button

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import org.dr460nf1r3.dragoneye.core.ui.R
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

private const val TEXT = "Remove filter"
private const val TOLERANCE = 0.6f

// An icon of 20 dp and a gap of 8 dp to the text. The round end of a container has 8 dp less space beside an icon.
private const val ICON_AND_GAP = 28f
private const val IN_CONTAINER = ICON_AND_GAP - 8f

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class ButtonIconTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `an icon needs the same space in each button`() {
        val buttons: Map<String, @Composable (Modifier, Int?) -> Unit> =
            mapOf(
                "first" to
                    { modifier, icon -> FirstButton(text = TEXT, onClick = {}, modifier = modifier, icon = icon) },
                "second" to
                    { modifier, icon -> SecondButton(text = TEXT, onClick = {}, modifier = modifier, icon = icon) },
                "other" to
                    { modifier, icon -> OtherButton(text = TEXT, onClick = {}, modifier = modifier, icon = icon) },
                "edge" to
                    { modifier, icon -> EdgeTextButton(text = TEXT, onClick = {}, modifier = modifier, icon = icon) },
                "bar" to
                    { modifier, icon -> BarTextButton(text = TEXT, onClick = {}, modifier = modifier, icon = icon) },
            )
        show {
            buttons.forEach { (name, button) ->
                button(Modifier.testTag(name), null)
                button(Modifier.testTag("$name with icon"), R.drawable.ui_delete)
            }
        }

        buttons.keys.forEach { name ->
            val added = placeOf("$name with icon").width - placeOf(name).width
            val expected = if (name in setOf("edge", "bar")) ICON_AND_GAP else IN_CONTAINER
            assertEquals(name, expected, added.value, TOLERANCE)
        }
    }

    @Test
    fun `the arrow of a menu needs the space of an icon`() {
        show {
            SecondButton(TEXT, {}, Modifier.testTag("plain"))
            SecondButton(text = TEXT, onClick = {}, modifier = Modifier.testTag("menu"), hasMenu = true)
        }

        assertEquals(IN_CONTAINER, (placeOf("menu").width - placeOf("plain").width).value, TOLERANCE)
    }

    @Test
    fun `an icon has 20 dp and is 8 dp before the text`() {
        show { OtherButton(text = TEXT, onClick = {}, icon = R.drawable.ui_browser, iconDescription = "Browser") }

        val icon = compose.onNodeWithContentDescription("Browser", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val text = compose.onNodeWithText(TEXT, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(20f to 20f, icon.width.value to icon.height.value)
        assertEquals(8f, (text.left - icon.right).value, TOLERANCE)
    }

    @Test
    fun `each line of a text starts beside the icon`() {
        val text = "Last 3 thousand hours"
        show {
            BarTextButton(text = text, onClick = {}, modifier = Modifier.width(160.dp), icon = R.drawable.ui_browser)
        }

        val layouts = mutableListOf<TextLayoutResult>()
        compose
            .onNodeWithText(text, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) {
                assertTrue(it(layouts))
            }
        val layout = layouts.single()
        assertEquals(listOf(0f, 0f), List(layout.lineCount, layout::getLineLeft))
    }

    @Test
    fun `a long value ends before the number of the others`() {
        show {
            SummaryButton(
                text = "a-very-long-name-of-a-host-that-has-no-space.example.org:9100",
                rest = " +3",
                onClick = {},
            ) {}
        }

        val rest = compose.onNodeWithText(" +3", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("The number has no space: $rest", rest.width > 10.dp && rest.right < 400.dp)
    }

    private fun show(content: @Composable () -> Unit) =
        compose.setContent { DragonEyeTheme(isMotionRemoved = true) { Column { content() } } }

    private fun placeOf(tag: String): DpRect = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot()
}
