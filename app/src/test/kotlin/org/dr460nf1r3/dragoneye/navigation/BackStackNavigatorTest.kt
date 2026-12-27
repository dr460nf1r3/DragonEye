package org.dr460nf1r3.dragoneye.navigation

import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.junit.Assert.assertEquals
import org.junit.Test

class BackStackNavigatorTest {
    private val backStack = mutableListOf<NavKey>(DashboardListKey)
    private val navigator = BackStackNavigator(backStack)

    @Test
    fun `two fast taps open one screen`() {
        navigator.open(SettingsKey)
        navigator.open(SettingsKey)

        assertEquals(listOf(DashboardListKey, SettingsKey), backStack)
    }

    @Test
    fun `back leaves the first screen`() {
        navigator.open(SettingsKey)
        repeat(2) { navigator.back() }

        assertEquals(listOf<NavKey>(DashboardListKey), backStack)
    }

    @Test
    fun `a top-level destination closes the screens above the first one`() {
        navigator.open(SettingsKey)
        navigator.open(ProfileKey("home"))

        navigator.switchTo(SettingsKey)
        assertEquals(listOf(DashboardListKey, SettingsKey), backStack)

        navigator.switchTo(DashboardListKey)
        assertEquals(listOf<NavKey>(DashboardListKey), backStack)
    }

    @Test
    fun `a link closes the screens that are open`() {
        navigator.open(ProfileKey("home"))

        navigator.show(listOf(DashboardListKey, SettingsKey))
        assertEquals(listOf(DashboardListKey, SettingsKey), backStack)

        navigator.show(listOf(SettingsKey, ProfileKey("home")))
        assertEquals(listOf(DashboardListKey, SettingsKey, ProfileKey("home")), backStack)
    }
}
