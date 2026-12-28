package org.dr460nf1r3.dragoneye.shell

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.WelcomeKey
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppearanceSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileData
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.profileDataOf
import org.dr460nf1r3.dragoneye.testing.fakes.sessionsOf
import org.dr460nf1r3.dragoneye.testing.fakes.signedInAs
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val OTHER = SAMPLE_PROFILE.copy(id = ProfileId("other"))

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ShellViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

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
            val profiles = FakeProfileStore(SAMPLE_PROFILE, OTHER)
            val model = model(profiles)
            assertEquals(ProfileKey(SAMPLE_PROFILE.id.value), model.loginScreen)

            profiles.activate(OTHER.id)

            assertEquals(ProfileKey("other"), model.loginScreen)
        }

    @Test
    fun `opens the settings for a login without a profile`() {
        assertEquals(SettingsKey, model(FakeProfileStore()).loginScreen)
    }

    @Test
    fun `the end of a session and the same user again are no change, another user is one`() =
        runTest {
            val profiles = FakeProfileStore(SAMPLE_PROFILE)
            val sessions = FakeSessions()
            val model = model(profiles, FakeProfileOwners(sessions, profiles))
            sessions.setState(SAMPLE_PROFILE.id, signedInAs("dragon"))
            sessions.setState(SAMPLE_PROFILE.id, SessionState.SignedOut)
            sessions.setState(SAMPLE_PROFILE.id, signedInAs("dragon"))
            assertEquals(0, model.userChanges.value)

            sessions.setState(SAMPLE_PROFILE.id, SessionState.SignedOut)
            assertEquals("nobody is no other user", 0, model.userChanges.value)
            sessions.setState(SAMPLE_PROFILE.id, signedInAs("other"))

            assertEquals(1, model.userChanges.value)
        }

    /** Android can end the process while the user signs in with the browser. */
    @Test
    fun `another user in the next process is a change`() =
        runTest {
            val profiles = FakeProfileStore(SAMPLE_PROFILE)
            val sessions = FakeSessions()
            val owners = FakeProfileOwners(sessions, profiles)
            val saved = SavedStateHandle()
            sessions.setState(SAMPLE_PROFILE.id, signedInAs("dragon"))
            model(profiles, owners, saved)
            sessions.setState(SAMPLE_PROFILE.id, signedInAs("other"))

            assertEquals(1, model(profiles, owners, saved.next()).userChanges.value)
        }

    @Test
    fun `another active profile and another address are changes, a new profile is none`() =
        runTest {
            val profiles = FakeProfileStore(SAMPLE_PROFILE)
            val model = model(profiles)
            profiles.save(OTHER)
            profiles.save(SAMPLE_PROFILE.copy(name = "Lab"))
            assertEquals(0, model.userChanges.value)

            profiles.activate(OTHER.id)
            assertEquals(1, model.userChanges.value)

            profiles.save(OTHER.copy(grafanaUrl = "https://other.example.org"))
            assertEquals(2, model.userChanges.value)
        }

    /** The screen of the sign-out can be closed by then. */
    @Test
    fun `says that data is left until a later attempt deletes it`() =
        runTest {
            val store = FakeProfileData().apply { isFailing = true }
            val data = profileDataOf { setOf(store) }
            val model = model(FakeProfileStore(SAMPLE_PROFILE), data = data)
            data.end(SAMPLE_PROFILE.id, ProfileEnd.SIGNED_OUT) { Outcome.Success(Unit) }
            assertEquals(true, model.dataLeft.value)

            store.isFailing = false
            data.repeat()

            assertEquals(false, model.dataLeft.value)
        }

    private fun SavedStateHandle.next() = SavedStateHandle(keys().associateWith { get<Any?>(it) })

    private fun model(
        profiles: FakeProfileStore,
        owners: ProfileOwners = FakeProfileOwners(sessionsOf(SAMPLE_PROFILE, OTHER)),
        saved: SavedStateHandle = SavedStateHandle(),
        data: AllProfileData = profileDataOf { emptySet() },
    ) = ShellViewModel(
        profiles = profiles,
        appearance = FakeAppearanceSettings(),
        owners = owners,
        data = data,
        saved = saved,
    )
}
