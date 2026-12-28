package org.dr460nf1r3.dragoneye.shell

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.auth.owner.ScreenOwner
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.WelcomeKey
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppearanceSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShellViewModelTest {
    private val sessions = FakeSessions()

    @Test
    fun `the first run opens the onboarding`() =
        runTest {
            val profiles = FakeProfileStore()
            val model = model(profiles)
            val firstRun = ShellState.Ready(listOf(DashboardListKey, WelcomeKey))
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
    fun `opens the settings for a login without a profile`() {
        assertEquals(SettingsKey, model(FakeProfileStore()).loginScreen)
    }

    @Test
    fun `the queries belong to the user of the active profile`() =
        runTest {
            val other = SAMPLE_PROFILE.copy(id = ProfileId("other"))
            val profiles = FakeProfileStore(SAMPLE_PROFILE, other)
            sessions
                .setState(
                    SAMPLE_PROFILE.id,
                    SessionState.SignedIn(UserIdentity("dragon", displayName = null, email = null)),
                )
            val model = model(profiles)
            assertEquals(ownerOf(SAMPLE_PROFILE, user = "dragon"), model.owner.value)

            sessions.signOut(SAMPLE_PROFILE.id)
            assertEquals(ownerOf(SAMPLE_PROFILE), model.owner.value)

            profiles.activate(other.id)
            assertEquals(ownerOf(other), model.owner.value)

            val moved = other.copy(grafanaUrl = "https://other.example.org")
            profiles.save(moved)
            assertEquals(ownerOf(moved), model.owner.value)
        }

    @Test
    fun `without a profile the queries belong to nobody`() {
        assertEquals(ScreenOwner(), model(FakeProfileStore()).owner.value)
    }

    private fun ownerOf(
        profile: Profile,
        user: String? = null,
    ) = ScreenOwner(profile.id, profile.grafanaUrl, user)

    private fun model(profiles: FakeProfileStore) = ShellViewModel(profiles, FakeAppearanceSettings(), sessions)
}
