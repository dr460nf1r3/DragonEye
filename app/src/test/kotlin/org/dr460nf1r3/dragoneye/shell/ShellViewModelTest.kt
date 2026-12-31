package org.dr460nf1r3.dragoneye.shell

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.auth.owner.ScreenOwner
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.WelcomeKey
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblems
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertListSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppearanceSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileData
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.profileDataOf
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
    private val sessions = FakeSessions()
    private val alertList = FakeAlertListSettings()
    private val assistant = ChosenAssistant()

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

    /** The Android Keystore can be busy at the start and also later. */
    @Test
    fun `a login that the phone cannot read keeps the owner, and a start without it has no user`() {
        val model = model(FakeProfileStore(SAMPLE_PROFILE))
        sessions.setState(SAMPLE_PROFILE.id, signedInAs("dragon"))

        sessions.setState(SAMPLE_PROFILE.id, SessionState.Unreadable)

        assertEquals(ownerOf(SAMPLE_PROFILE, user = "dragon"), model.owner.value)
        assertEquals(ownerOf(SAMPLE_PROFILE), model(FakeProfileStore(SAMPLE_PROFILE)).owner.value)
    }

    @Test
    fun `the alert list belongs to all profiles only if it shows more than one`() =
        runTest {
            val profiles = FakeProfileStore(SAMPLE_PROFILE)
            alertList.setAllProfiles(true)
            val model = model(profiles)
            val one = listOf(ownerOf(SAMPLE_PROFILE))
            assertEquals(AllOwners(one, isShared = false), model.allOwners.value)

            profiles.save(OTHER)
            assertEquals(AllOwners(one + ownerOf(OTHER), isShared = true), model.allOwners.value)

            alertList.setAllProfiles(false)
            assertEquals(AllOwners(one + ownerOf(OTHER), isShared = false), model.allOwners.value)
        }

    /** The screen of the sign-out can be closed by then. */
    @Test
    fun `says that data is left until a later attempt deletes it`() =
        runTest {
            val store = FakeProfileData().apply { isFailing = true }
            val data = profileDataOf { setOf(store) }
            val model = model(FakeProfileStore(SAMPLE_PROFILE), data)
            data.end(SAMPLE_PROFILE.id, ProfileEnd.SIGNED_OUT) { Outcome.Success(Unit) }
            assertEquals(true, model.dataLeft.value)

            store.isFailing = false
            data.repeat()

            assertEquals(false, model.dataLeft.value)
        }

    @Test
    fun `the assistant is on while the active profile has a connection that exists`() =
        runTest {
            val profiles = FakeProfileStore(SAMPLE_PROFILE, OTHER)
            val model = model(profiles)
            assertEquals(false, model.assistantOn.value)

            assistant.chosen.value = SAMPLE_PROFILE.id
            assertEquals(true, model.assistantOn.value)

            profiles.activate(OTHER.id)
            assertEquals(false, model.assistantOn.value)

            profiles.activate(SAMPLE_PROFILE.id)
            assistant.connectionLeft.value = false
            assertEquals(false, model.assistantOn.value)
        }

    private fun ownerOf(
        profile: Profile,
        user: String? = null,
    ) = ScreenOwner(profile.id, profile.grafanaUrl, user)

    private fun model(
        profiles: FakeProfileStore,
        data: AllProfileData = profileDataOf { emptySet() },
    ) = ShellViewModel(
        profiles = profiles,
        owners = ShellOwners(profiles, sessions, alertList),
        appearance = FakeAppearanceSettings(),
        data = data,
        assistant = assistant,
        silences = SilenceProblems(FakeProfileOwners(sessions)),
    )
}
