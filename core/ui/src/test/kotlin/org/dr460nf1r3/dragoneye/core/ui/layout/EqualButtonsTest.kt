package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val SHORT = "Reset zoom"
private const val LONG = "Für das Dashboard verwenden"
private val LINE = 368.dp

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp")
class EqualButtonsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `two buttons share the line`() {
        val (first, second) = placesOf(SHORT, "Use")

        assertEquals(DpRect(left = 0.dp, top = first.top, right = 180.dp, bottom = first.bottom), first)
        assertEquals(DpRect(left = 188.dp, top = first.top, right = LINE, bottom = first.bottom), second)
    }

    @Test
    @Config(fontScale = 2f)
    fun `buttons with long labels are below each other`() {
        val (first, second) = placesOf(SHORT, LONG)

        assertEquals(listOf(LINE, LINE), listOf(first.width, second.width))
        assertEquals(first.height, second.height)
        assertEquals(8f, (second.top - first.bottom).value, 0.5f)
    }

    @Test
    fun `a single button is in the middle`() {
        val (only) = placesOf(SHORT)

        assertTrue("$only", only.width < LINE / 2)
        assertEquals(only.left.value, (LINE - only.right).value, 1f)
    }

    private fun placesOf(vararg labels: String): List<DpRect> {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                EqualButtons(Modifier.width(LINE)) {
                    labels.forEachIndexed { index, label ->
                        if (index ==
                            0
                        ) {
                            OutlinedButton(onClick = {}) { Text(label) }
                        } else {
                            Button(onClick = {}) { Text(label) }
                        }
                    }
                }
            }
        }
        return labels.map { compose.onNodeWithText(it).getUnclippedBoundsInRoot() }
    }
}
