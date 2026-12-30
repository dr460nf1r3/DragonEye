package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.label.ChoiceChip
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Material puts a chip of 32 dp in a space of 48 dp, so without a correction two rows are further apart. */
@RunWith(RobolectricTestRunner::class)
class ChipRowTest {
    @get:Rule
    val compose = createComposeRule()

    private val tapped = mutableListOf<String>()

    @Test
    fun `the gap between two rows of chips is the one between two chips`() {
        show { NAMES.forEach { name -> Chip(name) } }

        assertEqualGaps()
    }

    @Test
    fun `the gap between two rows of buttons is the one between two buttons`() {
        show { NAMES.forEach { name -> FilledTonalButton(onClick = {}, Modifier.width(ITEM_WIDTH)) { Text(name) } } }

        assertEqualGaps()
    }

    @Test
    fun `a chip keeps a touch target of 48 dp`() {
        show { NAMES.forEach { name -> Chip(name) } }

        compose.onNodeWithText(NAMES.first()).assertTouchHeightIsEqualTo(48.dp)
    }

    @Test
    fun `a tap next to a chip in a list still reaches it`() {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                LazyColumn { item { ChipRow { Chip(NAMES.first(), onClick = { tapped += NAMES.first() }) } } }
            }
        }

        compose.onNodeWithText(NAMES.first()).performTouchInput {
            click(Offset(x = centerX, y = bottom + 6.dp.toPx()))
        }

        assertEquals(listOf(NAMES.first()), tapped)
    }

    private fun show(content: @Composable () -> Unit) {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) { ChipRow(Modifier.width(ROW_WIDTH)) { content() } }
        }
    }

    private fun assertEqualGaps() {
        val (first, second, third) = NAMES.map(::boundsOf)
        val inRow = second.left - first.right
        val betweenRows = third.top - first.bottom

        assertEquals("the gap in a row", GAP.value, inRow.value, TOLERANCE)
        assertEquals("the gap between two rows", inRow.value, betweenRows.value, TOLERANCE)
    }

    private fun boundsOf(text: String): DpRect = compose.onNodeWithText(text).getUnclippedBoundsInRoot()

    private companion object {
        // Two elements fit in a row, and the third one is below the first.
        val ROW_WIDTH: Dp = 220.dp
        val GAP: Dp = 8.dp
        const val TOLERANCE = 0.6f
        val NAMES = listOf("Warning alerts", "Critical alerts", "Silenced alerts")
    }
}

private val ITEM_WIDTH = 100.dp

@Composable
private fun Chip(
    name: String,
    onClick: () -> Unit = {},
) {
    ChoiceChip(text = name, isChosen = false, onClick = onClick, modifier = Modifier.width(ITEM_WIDTH))
}
