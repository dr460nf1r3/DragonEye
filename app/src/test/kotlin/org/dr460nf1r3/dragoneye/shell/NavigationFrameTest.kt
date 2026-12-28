package org.dr460nf1r3.dragoneye.shell

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertKey
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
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
        show(Destinations(Destinations.forProfile(hasLogs = true).all.take(1)), DashboardListKey)

        compose.onNodeWithText("content").assertIsDisplayed()
        compose.onNodeWithText("Dashboards").assertDoesNotExist()
    }

    @Test
    fun `the bar marks the current destination and opens the other one`() {
        show(Destinations.forProfile(hasLogs = true), DashboardListKey)

        compose.onNodeWithText("Dashboards").assertIsSelected()
        compose.onNodeWithText("Alerts").performClick()

        compose.runOnIdle { assertEquals(AlertListKey(), selected) }
    }

    @Test
    fun `without a data source there is no destination for the logs`() {
        show(Destinations.forProfile(hasLogs = false), DashboardListKey)

        compose.onNodeWithText("Query").assertIsDisplayed()
        compose.onNodeWithText("Logs").assertDoesNotExist()
    }

    @Test
    fun `a screen below a destination has no bar`() {
        show(Destinations.forProfile(hasLogs = true), AlertListKey(), AlertKey("1"))

        compose.onNodeWithText("Dashboards").assertDoesNotExist()
    }

    @Test
    fun `the rail marks the destination of the open screen`() {
        show(Destinations.forProfile(hasLogs = true), DashboardListKey, AlertListKey(), AlertKey("1"), isWide = true)

        compose.onNodeWithText("Alerts").assertIsSelected()
        compose.onNodeWithText("Dashboards").assertIsNotSelected()
    }

    private fun show(
        destinations: Destinations,
        vararg backStack: NavKey,
        isWide: Boolean = false,
    ) = compose.setContent {
        NavigationFrame(
            destinations = destinations,
            place = destinations.placeIn(backStack.toList()),
            isWide = isWide,
            onSelect = { selected = it },
        ) { Text("content") }
    }
}
