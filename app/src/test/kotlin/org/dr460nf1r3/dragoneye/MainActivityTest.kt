package org.dr460nf1r3.dragoneye

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Runs with the real object graph, so it fails when a module lacks a binding. */
@RunWith(RobolectricTestRunner::class)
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
    fun `the first profile leads to the settings and not back into the onboarding`() {
        app.addProfile()

        app.openUpdates().assertIsDisplayed()
        app.goBack()

        app.waitFor(SIGNED_OUT, "the settings do not lead back to the dashboards")
    }
}
