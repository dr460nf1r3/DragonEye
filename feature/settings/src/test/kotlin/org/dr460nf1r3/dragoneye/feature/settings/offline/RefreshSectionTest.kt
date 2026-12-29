package org.dr460nf1r3.dragoneye.feature.settings.offline

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.kept.RefreshInterval
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RefreshSectionTest {
    @get:Rule
    val compose = createComposeRule()

    private var choices by mutableStateOf(ProfileOffline())

    @Test
    fun `the user turns it on, changes both conditions and turns it off`() {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                RefreshSection(BackgroundRefresh(isPossible = true, choices), onChange = { choices = it(choices) })
            }
        }
        compose.onNodeWithText("Only while charging").assertDoesNotExist()

        choose("Every 2 hours")
        compose.onNodeWithText("Only on an unmetered network").performClick()
        compose.onNodeWithText("Only while charging").performClick()
        val chosen = ProfileOffline(RefreshInterval.TWO_HOURS, isUnmeteredOnly = false, isChargingOnly = false)
        assertEquals(chosen, compose.runOnIdle { choices })
        compose.onNodeWithText("No dashboard has a star yet, so there is nothing to refresh.").assertIsDisplayed()

        choose("Off")
        assertEquals(chosen.copy(interval = null), compose.runOnIdle { choices })
    }

    private fun choose(name: String) {
        compose.onNodeWithText("Refresh starred dashboards").performClick()
        compose.onNodeWithText(name).performScrollTo().performClick()
        compose.waitForIdle()
    }
}
