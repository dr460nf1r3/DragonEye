package org.dr460nf1r3.dragoneye.core.variableview

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.screens.BackGesture
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PageStackTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var pages by mutableStateOf(listOf("list", "job"))
    private val gesture by lazy { BackGesture(compose.activity.onBackPressedDispatcher) }

    @Before
    fun openPages() {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = false) {
                PageStack(StableList(pages), onBack = { pages = pages.dropLast(1) }) { Text(it) }
            }
        }
    }

    @Test
    fun `the page before follows the gesture and stays at its end`() {
        back { startTo(progress = 0.5f) }
        compose.onNodeWithText("list").assertExists()
        compose.onNodeWithText("job").assertExists()

        back { finish() }
        assertEquals(listOf("list"), pages)
        compose.onNodeWithText("job").assertDoesNotExist()
    }

    @Test
    fun `the page stays if the user stops the gesture`() {
        back { startTo(progress = 0.5f) }
        back { cancel() }

        assertEquals(listOf("list", "job"), pages)
        compose.onNodeWithText("job").assertExists()
        compose.onNodeWithText("list").assertDoesNotExist()
    }

    private fun back(event: BackGesture.() -> Unit) {
        compose.runOnUiThread { gesture.event() }
        compose.waitForIdle()
    }
}
