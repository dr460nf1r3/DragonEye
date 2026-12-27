package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcher
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CloseOnBackTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var closed = 0

    @Before
    fun openList() {
        compose.setContent {
            val progress by closeOnBack(isOpen = true, onClose = { closed++ })
            Text("closed by $progress")
        }
    }

    @Test
    fun `the list follows the gesture and closes at its end`() {
        startGesture()
        compose.onNodeWithText("closed by 0.5").assertExists()
        assertEquals(0, closed)

        back { onBackPressed() }
        assertEquals(1, closed)
    }

    @Test
    fun `the list is whole again if the user stops the gesture`() {
        startGesture()
        back { dispatchOnBackCancelled() }

        compose.onNodeWithText("closed by 0.0").assertExists()
        assertEquals(0, closed)
    }

    private fun startGesture() {
        back { dispatchOnBackStarted(eventOf(progress = 0f)) }
        back { dispatchOnBackProgressed(eventOf(progress = 0.5f)) }
    }

    private fun back(event: OnBackPressedDispatcher.() -> Unit) {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.event() }
        compose.waitForIdle()
    }

    private fun eventOf(progress: Float) =
        BackEventCompat(touchX = 0f, touchY = 0f, progress = progress, swipeEdge = BackEventCompat.EDGE_LEFT)
}
