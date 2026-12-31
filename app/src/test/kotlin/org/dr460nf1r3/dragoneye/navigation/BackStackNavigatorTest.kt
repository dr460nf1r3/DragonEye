package org.dr460nf1r3.dragoneye.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.link.LinkedScreens
import org.junit.Assert.assertEquals
import org.junit.Test

private val HOME = ProfileId("home")

class BackStackNavigatorTest {
    private val backStack = NavBackStack<NavKey>(DashboardListKey)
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
    fun `a reset leaves the first screen`() {
        navigator.open(ConsoleKey())
        navigator.open(SettingsKey)

        navigator.reset()

        assertEquals(listOf<NavKey>(DashboardListKey), backStack)
    }

    @Test
    fun `a reset can keep a screen, also one that is not the last`() {
        listOf(ConsoleKey(), SettingsKey, ProfileKey("home")).forEach(navigator::open)

        navigator.reset(isKept = { it is SettingsKey })

        assertEquals(listOf(DashboardListKey, SettingsKey), backStack)
    }

    @Test
    fun `a link closes the screens that are open`() {
        navigator.open(ProfileKey("home"))

        navigator.follow(LinkedScreens(HOME, listOf(DashboardListKey, SettingsKey), isAbove = false))
        assertEquals(listOf(DashboardListKey, SettingsKey), backStack)

        navigator.follow(LinkedScreens(HOME, listOf(SettingsKey, ProfileKey("home")), isAbove = false))
        assertEquals(listOf(DashboardListKey, SettingsKey, ProfileKey("home")), backStack)
    }

    @Test
    fun `a notification keeps the screens that are open`() {
        navigator.open(ProfileKey("home"))

        repeat(2) { navigator.follow(LinkedScreens(HOME, listOf(SettingsKey), isAbove = true)) }

        assertEquals(listOf(DashboardListKey, ProfileKey("home"), SettingsKey), backStack)
    }
}
