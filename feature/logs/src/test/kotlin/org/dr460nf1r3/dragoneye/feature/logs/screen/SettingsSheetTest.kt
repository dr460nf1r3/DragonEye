package org.dr460nf1r3.dragoneye.feature.logs.screen

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingsSheetTest {
    @get:Rule
    val compose = createComposeRule()

    /** The phone writes a file for the first choice, and until then the sheet shows the old settings. */
    @Test
    fun `a second fast choice keeps the first one`() {
        var stored = LogSettings()
        compose.setContent {
            Themed { SettingsSheet(settings = LogSettings(), onChange = { stored = it(stored) }, onDismiss = {}) }
        }

        compose.onNodeWithText("Wrap long lines").performClick()
        compose.onNodeWithText("2,000").performClick()

        compose.runOnIdle { assertEquals(LogSettings(isWrapped = false, limit = 2_000), stored) }
    }
}
