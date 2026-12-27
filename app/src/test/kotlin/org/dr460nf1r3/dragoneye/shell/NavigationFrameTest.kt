package org.dr460nf1r3.dragoneye.shell

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NavigationFrameTest {
    @get:Rule
    val compose = createComposeRule()

    private var selected: NavKey? = null

    @Test
    fun `a single destination has no navigation`() {
        show(Destinations.DEFAULT, DashboardListKey)

        compose.onNodeWithText("content").assertIsDisplayed()
        compose.onNodeWithText("Dashboards").assertDoesNotExist()
    }

    @Test
    fun `the bar marks the current destination and opens the other one`() {
        show(TWO_DESTINATIONS, DashboardListKey)

        compose.onNodeWithText("Dashboards").assertIsSelected()
        compose.onNodeWithText("Unlock").performClick()

        compose.runOnIdle { assertEquals(SettingsKey, selected) }
    }

    @Test
    fun `a screen below a destination has no bar`() {
        show(TWO_DESTINATIONS, ProfileKey("home"))

        compose.onNodeWithText("Dashboards").assertDoesNotExist()
    }

    private fun show(
        destinations: Destinations,
        current: NavKey,
    ) = compose.setContent {
        NavigationFrame(
            destinations = destinations,
            current = current,
            isWide = false,
            onSelect = { selected = it },
        ) { Text("content") }
    }
}
