package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.testing.screens.BackGesture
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
    private val gesture by lazy { BackGesture(compose.activity.onBackPressedDispatcher) }

    @Before
    fun openList() {
        compose.setContent {
            val progress by closeOnBack(isOpen = true, onClose = { closed++ })
            Text("closed by $progress")
        }
    }

    @Test
    fun `the list follows the gesture and closes at its end`() {
        back { startTo(progress = 0.5f) }
        compose.onNodeWithText("closed by 0.5").assertExists()
        assertEquals(0, closed)

        back { finish() }
        assertEquals(1, closed)
    }

    @Test
    fun `the list is whole again if the user stops the gesture`() {
        back { startTo(progress = 0.5f) }
        back { cancel() }

        compose.onNodeWithText("closed by 0.0").assertExists()
        assertEquals(0, closed)
    }

    private fun back(event: BackGesture.() -> Unit) {
        compose.runOnUiThread { gesture.event() }
        compose.waitForIdle()
    }
}
