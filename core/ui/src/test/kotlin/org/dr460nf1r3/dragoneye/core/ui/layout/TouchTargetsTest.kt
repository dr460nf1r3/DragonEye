package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.testing.screens.assertTouchTargets
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The check of all screens must find a small element, or it proves nothing. */
@RunWith(RobolectricTestRunner::class)
class TouchTargetsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `two small elements need the space of a finger between them`() {
        show(gap = 24.dp)

        compose.assertTouchTargets()
    }

    @Test
    fun `small elements without this space are refused`() {
        show(gap = 4.dp)

        assertThrows(IllegalStateException::class.java) { compose.assertTouchTargets() }
    }

    private fun show(gap: Dp) =
        compose.setContent {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                repeat(2) { Box(Modifier.size(24.dp).clickable {}) }
            }
        }
}
