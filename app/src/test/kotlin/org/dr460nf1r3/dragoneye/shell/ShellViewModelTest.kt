package org.dr460nf1r3.dragoneye.shell

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileFormKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
class ShellViewModelTest {
    @Test
    fun `the first run opens the form for a profile`() =
        runTest {
            val profiles = FakeProfileStore()
            val model = ShellViewModel(profiles)
            val firstRun = ShellState.Ready(listOf(DashboardListKey, SettingsKey, ProfileFormKey(id = null)))
            assertEquals(firstRun, model.state.value)

            profiles.save(SAMPLE_PROFILE)

            assertEquals("a saved profile must not move the user", firstRun, model.state.value)
        }

    @Test
    fun `a later start opens the dashboards`() {
        val model = ShellViewModel(FakeProfileStore(SAMPLE_PROFILE))

        assertEquals(ShellState.Ready(listOf(DashboardListKey)), model.state.value)
    }

    @Test
    fun `the logs are there while the active profile has a data source for them`() =
        runTest {
            val profiles = FakeProfileStore(SAMPLE_PROFILE)
            val model = ShellViewModel(profiles)

            profiles.save(SAMPLE_PROFILE.copy(lokiUid = "loki"))
            ShadowLooper.idleMainLooper()
            assertEquals(ShellState.Ready(listOf(DashboardListKey), hasLogs = true), model.state.value)

            profiles.save(SAMPLE_PROFILE)
            ShadowLooper.idleMainLooper()
            assertEquals(ShellState.Ready(listOf(DashboardListKey)), model.state.value)
        }

    @Test
    fun `signs in on the screen of the profile that is active at that time`() =
        runTest {
            val other = SAMPLE_PROFILE.copy(id = ProfileId("other"))
            val profiles = FakeProfileStore(SAMPLE_PROFILE, other)
            val model = ShellViewModel(profiles)
            assertEquals(ProfileKey(SAMPLE_PROFILE.id.value), model.loginScreen)

            profiles.activate(other.id)

            assertEquals(ProfileKey("other"), model.loginScreen)
        }

    @Test
    fun `opens the settings for a login without a profile`() {
        assertEquals(SettingsKey, ShellViewModel(FakeProfileStore()).loginScreen)
    }
}
