package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Material puts a floating button 16 dp from the edges, and the margin of a wide window is larger. */
@RunWith(RobolectricTestRunner::class)
class AddButtonTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `on a phone the button is one margin from the edges`() = assertMargin(16f)

    @Test
    @Config(qualifiers = "w900dp-h800dp")
    fun `in a wide window the button is one margin from the edges`() = assertMargin(24f)

    private fun assertMargin(margin: Float) {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                Scaffold(floatingActionButton = { AddButton("New silence", onClick = {}) }) { insets ->
                    Box(Modifier.padding(insets))
                }
            }
        }
        val window = compose.onRoot().getUnclippedBoundsInRoot()
        val button = compose.onNodeWithContentDescription("New silence").getUnclippedBoundsInRoot()

        assertEquals("the end", margin, (window.right - button.right).value, 1f)
        assertEquals("the bottom", margin, (window.bottom - button.bottom).value, 1f)
    }
}
