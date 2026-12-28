package org.dr460nf1r3.dragoneye

import android.app.UiModeManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Runs with the real object graph, so it fails when a module lacks a binding. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app by lazy { RealScreens(compose) }

    @Test
    fun `the first run leads through the onboarding, and back leads out of it to the dashboards`() {
        app.openForm()

        app.goBack()
        compose.onNodeWithText("Look for updates?").assertIsDisplayed()
        repeat(2) { app.goBack() }

        compose.onNodeWithText("No profile").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w400dp-h860dp-notnight")
    fun `the open activity gets the chosen colours and theme`() {
        app.addProfile()
        app.goBack()
        app.waitFor(hasText("DragonEye colours"), "the login does not lead back to the settings")
        val wallpaper = background()

        compose.onNodeWithText("DragonEye colours").performScrollTo().performClick()
        compose.waitFor("the chosen colours are not shown") { background() != wallpaper }
        compose.onNodeWithText("Dark").performClick()

        val nightMode = shadowOf(compose.activity.getSystemService(UiModeManager::class.java))
        compose.waitFor("Android does not get the chosen theme") {
            nightMode.applicationNightMode == UiModeManager.MODE_NIGHT_YES
        }
    }

    @Test
    fun `the first profile leads to the settings and not back into the onboarding`() {
        app.addProfile()

        app.openUpdates().assertIsDisplayed()
        app.goBack()

        app.waitFor(SIGNED_OUT, "the settings do not lead back to the dashboards")
    }

    private fun background(): Color =
        compose
            .onRoot()
            .captureToImage()
            .toPixelMap()
            .run { get(x = 0, y = height / 2) }
}
