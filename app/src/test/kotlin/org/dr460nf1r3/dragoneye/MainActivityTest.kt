package org.dr460nf1r3.dragoneye

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val FORM = hasSetTextAction() and hasText("Grafana URL")

/** Runs with the real object graph, so it fails when a module lacks a binding. */
@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `the first run asks for a profile and leads back to the settings and the dashboards`() {
        compose.waitUntil(timeoutMillis = 10_000) { compose.onAllNodes(FORM).fetchSemanticsNodes().isNotEmpty() }

        repeat(2) { compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() } }

        compose.onNodeWithText("No profile").assertIsDisplayed()
    }
}
