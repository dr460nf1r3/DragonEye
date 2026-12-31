package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import org.dr460nf1r3.dragoneye.core.look.R
import org.dr460nf1r3.dragoneye.core.ui.button.EdgeTextButton
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Material puts space around the text and the icon of a button without a container, so they miss the content edge. */
@RunWith(RobolectricTestRunner::class)
class EdgeButtonsTest {
    @get:Rule
    val compose = createComposeRule()

    private var taps = 0

    @Test
    fun `the label starts on the content edge`() {
        show { TextAtStart("Clear filters", ::tap) }

        assertEquals(edge().left.value, label("Clear filters").left.value, TOLERANCE)
    }

    @Test
    fun `a label that is narrower than a button also starts there`() {
        show { TextAtStart("On", ::tap) }

        assertEquals(edge().left.value, label("On").left.value, TOLERANCE)
    }

    @Test
    fun `in a language from right to left the label starts at the right`() {
        show(LayoutDirection.Rtl) { TextAtStart("Clear filters", ::tap) }

        assertEquals(edge().right.value, label("Clear filters").right.value, TOLERANCE)
    }

    @Test
    fun `a tap in the margin before the label reaches the button`() {
        show { TextAtStart("Clear filters", ::tap) }
        compose.onNodeWithTag(EDGE).performTouchInput { click(Offset(x = -8.dp.toPx(), y = centerY)) }

        assertEquals(1, taps)
    }

    @Test
    fun `an icon ends on the content edge with and without the space of Material`() {
        show {
            Column {
                IconAtEnd("reserved", ::tap)
                VisibleSizes { IconAtEnd("visible", ::tap) }
            }
        }

        listOf("reserved", "visible").forEach { name ->
            assertEquals(name, edge().right.value, icon(name).right.value, TOLERANCE)
        }
    }

    @Test
    fun `the action of a heading ends on the content edge and continues into the gap below the line`() {
        show { SectionHeading("Recent", HeadingAction("Clear", description = "Clear all", onClick = ::tap)) }

        assertEquals(edge().right.value, label("Clear").right.value, TOLERANCE)
        compose.onNodeWithTag(EDGE).performTouchInput {
            click(Offset(x = right - 8.dp.toPx(), y = bottom + 6.dp.toPx()))
        }
        assertEquals(1, taps)
    }

    @Test
    fun `an icon in a corner starts at the top of the content`() {
        show { IconAtEnd("corner", ::tap, isAtTop = true) }

        assertEquals(edge().top.value, icon("corner").top.value, TOLERANCE)
        assertEquals(edge().right.value, icon("corner").right.value, TOLERANCE)
    }

    @Test
    fun `a tap in the margin behind the icon reaches the button`() {
        show { IconAtEnd("remove", ::tap) }
        compose.onNodeWithTag(EDGE).performTouchInput { click(Offset(x = right + 8.dp.toPx(), y = centerY)) }

        assertEquals(1, taps)
    }

    private fun tap() {
        taps += 1
    }

    private fun show(
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable () -> Unit,
    ) {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    Box(Modifier.padding(16.dp).width(300.dp).testTag(EDGE)) { content() }
                }
            }
        }
    }

    private fun edge(): DpRect = compose.onNodeWithTag(EDGE).getUnclippedBoundsInRoot()

    private fun label(text: String): DpRect =
        compose.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun icon(name: String): DpRect {
        val bounds = compose.onNodeWithContentDescription(name, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals("the size of the icon", 24f to 24f, bounds.width.value to bounds.height.value)
        return bounds
    }

    private companion object {
        const val EDGE = "content"
        const val TOLERANCE = 0.6f
    }
}

@Composable
private fun TextAtStart(
    text: String,
    onClick: () -> Unit,
) {
    VisibleSizes { EdgeTextButton(text, onClick) }
}

@Composable
private fun IconAtEnd(
    name: String,
    onClick: () -> Unit,
    isAtTop: Boolean = false,
) {
    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
        IconButton(onClick = onClick, modifier = Modifier.iconAtEnd(isAtTop)) {
            Icon(painterResource(R.drawable.look_critical), contentDescription = name)
        }
    }
}
