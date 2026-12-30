package org.dr460nf1r3.dragoneye.core.ui.label

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val ONE = "one"
private const val SEVERAL = "several"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PillTest {
    @get:Rule
    val compose = createComposeRule()

    private var taps = 0
    private lateinit var shape: Shape
    private lateinit var density: Density

    @Test
    fun `a pill with one line has round ends, and one with several lines keeps its text`() = assertShapes()

    @Test
    @Config(fontScale = 2f)
    fun `the same applies to a large font`() = assertShapes()

    @Test
    fun `a matcher has its operator between the name and the bold value`() {
        val matcher = LabelMatcher(name = "instance", value = "node.*", operation = LabelMatcher.Operation.MATCHES)
        show { Pill(matcher.toPillText()) }

        val text =
            compose
                .onNodeWithText("instance =~ node.*")
                .assertHasNoClickAction()
                .fetchSemanticsNode()
                .config[SemanticsProperties.Text]
                .single()
        val bold = text.spanStyles.single { it.item.fontWeight == FontWeight.Bold }
        assertEquals("node.*", text.substring(startIndex = bold.start, endIndex = bold.end))
    }

    @Test
    fun `a value that nobody would see has quotation marks`() {
        val values = listOf("", " ", "web ", "a\nb", "web").map { LabelMatcher(name = "job", value = it) }

        assertEquals(
            listOf("\"\"", """" """", """"web """", """"a\nb"""", "web"),
            values.map { it.toPillText().value },
        )
    }

    @Test
    fun `a pill that reacts to a tap is a button`() {
        show { Pill(PillText("deploy"), onClick = { taps++ }) }

        compose.onNodeWithText("deploy").assert(BUTTON).performClick()

        assertEquals(1, taps)
    }

    @Test
    fun `a tap removes a chip, and TalkBack says so`() {
        show { RemovableChip(PillText("deploy"), description = "Remove deploy", onRemove = { taps++ }) }

        compose.onNodeWithContentDescription("Remove deploy").assert(BUTTON).performClick()

        assertEquals(1, taps)
    }

    private fun assertShapes() {
        show {
            shape = pillShape()
            density = LocalDensity.current
            Pill(PillText("web"), Modifier.testTag(ONE))
            Pill(PillText("system.slice/".repeat(20)), Modifier.testTag(SEVERAL))
        }
        val one = heightOf(ONE)
        val several = heightOf(SEVERAL)

        assertEquals("the end of one line", one.value / 2, radiusFor(one).value, 0.6f)
        assertTrue("$several has several lines", several > one * 2)
        val radius = radiusFor(several).value
        val textCorner = Offset(x = radius - PADDING_START, y = radius - PADDING_TOP)
        assertTrue("the corner of the text is outside", textCorner.getDistance() <= radius)
    }

    private fun radiusFor(height: Dp): Dp =
        with(density) {
            val size = Size(width = 200.dp.toPx(), height = height.toPx())
            val outline = shape.createOutline(size, LayoutDirection.Ltr, this) as Outline.Rounded
            outline.roundRect.topLeftCornerRadius.x
                .toDp()
        }

    private fun heightOf(tag: String) = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot().height

    private fun show(content: @Composable () -> Unit) {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) { Column(Modifier.width(300.dp)) { content() } }
        }
    }

    private companion object {
        // The space of the text in a pill, in dp.
        const val PADDING_START = 12f
        const val PADDING_TOP = 4f
        val BUTTON = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    }
}
