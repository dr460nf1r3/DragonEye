package org.dr460nf1r3.dragoneye

import android.app.UiModeManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val FORM = hasSetTextAction() and hasText("Grafana URL")

/** Runs with the real object graph, so it fails when a module lacks a binding. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `the first run asks for a profile and leads back to the settings and the dashboards`() {
        waitForForm()

        repeat(2) { goBack() }

        compose.onNodeWithText("No profile").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w400dp-h860dp-notnight")
    fun `the open activity gets the chosen colours and theme`() {
        waitForForm()
        goBack()
        val wallpaper = background()

        compose.onNodeWithText("DragonEye colours").performScrollTo().performClick()
        compose.waitUntil(timeoutMillis = 10_000) { background() != wallpaper }
        compose.onNodeWithText("Dark").performClick()

        val nightMode = shadowOf(compose.activity.getSystemService(UiModeManager::class.java))
        compose.waitUntil(timeoutMillis = 10_000) {
            nightMode.applicationNightMode == UiModeManager.MODE_NIGHT_YES
        }
    }

    private fun waitForForm() =
        compose.waitUntil(timeoutMillis = 10_000) { compose.onAllNodes(FORM).fetchSemanticsNodes().isNotEmpty() }

    private fun goBack() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    private fun background(): Color =
        compose
            .onRoot()
            .captureToImage()
            .toPixelMap()
            .run { get(x = 0, y = height / 2) }
}
