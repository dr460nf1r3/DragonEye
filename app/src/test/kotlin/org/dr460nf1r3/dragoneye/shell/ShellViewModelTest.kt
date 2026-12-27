package org.dr460nf1r3.dragoneye.shell

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileFormKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.push.NotificationTarget
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppearanceSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShellViewModelTest {
    @Test
    fun `the first run opens the form for a profile`() =
        runTest {
            val profiles = FakeProfileStore()
            val model = model(profiles)
            val firstRun = ShellState.Ready(listOf(DashboardListKey, SettingsKey, ProfileFormKey(id = null)))
            assertEquals(firstRun, model.state.value)

            profiles.save(SAMPLE_PROFILE)

            assertEquals("a saved profile must not move the user", firstRun, model.state.value)
        }

    @Test
    fun `a later start opens the dashboards`() {
        val model = model(FakeProfileStore(SAMPLE_PROFILE))

        assertEquals(ShellState.Ready(listOf(DashboardListKey)), model.state.value)
    }

    @Test
    fun `signs in on the screen of the profile that is active at that time`() =
        runTest {
            val other = SAMPLE_PROFILE.copy(id = ProfileId("other"))
            val profiles = FakeProfileStore(SAMPLE_PROFILE, other)
            val model = model(profiles)
            assertEquals(ProfileKey(SAMPLE_PROFILE.id.value), model.loginScreen)

            profiles.activate(other.id)

            assertEquals(ProfileKey("other"), model.loginScreen)
        }

    @Test
    fun `a notification opens the alerts of its profile`() =
        runTest {
            val other = SAMPLE_PROFILE.copy(id = ProfileId("other"))
            val profiles = FakeProfileStore(SAMPLE_PROFILE, other)
            val model = model(profiles)

            model.open(NotificationTarget(ProfileId("deleted"), emptyMap()))
            model.open(NotificationTarget(other.id, mapOf("job" to "node")))

            assertEquals(AlertListKey(listOf(LabelMatcher(name = "job", value = "node"))), model.links.first())
            assertEquals(other, profiles.active.first())
        }

    @Test
    fun `opens the settings for a login without a profile`() {
        assertEquals(SettingsKey, model(FakeProfileStore()).loginScreen)
    }

    private fun model(profiles: FakeProfileStore) = ShellViewModel(profiles, FakeAppearanceSettings())
}
