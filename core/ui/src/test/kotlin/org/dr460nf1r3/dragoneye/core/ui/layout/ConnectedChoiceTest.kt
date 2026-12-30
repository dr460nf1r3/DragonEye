package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private val OPTIONS = listOf("1 hour", "4 hours", "Until a time")
private val SHEET = 312.dp
private val NARROW = 200.dp
private const val HALF_DP = 0.5f

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ConnectedChoiceTest {
    @get:Rule
    val compose = createComposeRule()

    private var chosen by mutableStateOf<String?>("1 hour")
    private val taps = mutableListOf<String>()

    /** Android only counts the buttons of a group if each one tells whether it is selected. */
    @Test
    fun `TalkBack reads each button as one of a group with one choice`() {
        show()

        val radioButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
        val inGroup = hasAnyAncestor(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup))
        OPTIONS.forEach { compose.onNodeWithText(it).assert(radioButton and inGroup) }
        compose.onNodeWithText("1 hour").assertIsSelected()
        compose.onNodeWithText("4 hours").assertIsNotSelected()
    }

    @Test
    fun `a tap on the chosen button counts too, so it can open its picker again`() {
        show()

        repeat(2) { compose.onNodeWithText("Until a time").performClick() }

        assertEquals(listOf("Until a time", "Until a time"), taps)
    }

    @Test
    fun `no button is chosen if the value is another one`() {
        chosen = null
        show()

        OPTIONS.forEach { compose.onNodeWithText(it).assertIsNotSelected() }
    }

    @Test
    fun `filled buttons share the line and keep each label in one line`() {
        show(width = SHEET)

        val buttons = OPTIONS.map { compose.onNodeWithText(it).getBoundsInRoot() }
        assertEquals(0f, buttons.first().left.value, HALF_DP)
        assertEquals(SHEET.value, buttons.last().right.value, HALF_DP)
        assertEquals(listOf(ConnectedButtonHeight), buttons.map { it.height }.distinct())
    }

    @Test
    fun `filled buttons that do not fit use a second line, which they fill too`() {
        show(width = NARROW)

        val buttons = OPTIONS.map { compose.onNodeWithText(it).getBoundsInRoot() }
        assertEquals(NARROW.value, buttons[1].right.value, HALF_DP)
        assertEquals(0f, buttons.last().left.value, HALF_DP)
        assertEquals(NARROW.value, buttons.last().right.value, HALF_DP)
        assertTrue(buttons.last().top > buttons.first().bottom)
    }

    private fun show(width: Dp? = null) {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                ConnectedChoice(
                    modifier = width?.let { Modifier.width(it) } ?: Modifier,
                    isFilled = width != null,
                    options = OPTIONS,
                    chosen = chosen,
                    onChoose = { option ->
                        taps += option
                        chosen = option
                    },
                ) { it }
            }
        }
    }
}
