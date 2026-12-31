package org.dr460nf1r3.dragoneye.shell

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.feature.settings.profile.ProfileState
import org.dr460nf1r3.dragoneye.feature.settings.profile.ProfileViewModel
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblems
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertListSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppearanceSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileData
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.FakeStorageKey
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.profileDataOf
import org.dr460nf1r3.dragoneye.testing.fakes.startSession
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val HOME = "home"
private const val WORK = "work"

/** What the user sees when the phone cannot delete a profile. The sign-out comes first and closes the screens. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ProfileEndInShellTest {
    @get:Rule
    val compose = createComposeRule()

    private val saved =
        FakeProfileStore(
            SAMPLE_PROFILE.copy(id = ProfileId(HOME), name = HOME),
            SAMPLE_PROFILE.copy(id = ProfileId(WORK), name = WORK),
        )
    private val sessions = FakeSessions()
    private val store = FakeProfileData().apply { isFailing = true }
    private val data = profileDataOf { setOf(store) }
    private val profiles =
        object : ProfileStore by saved {
            override suspend fun delete(id: ProfileId) {
                data.end(id, ProfileEnd.DELETED) { Outcome.Success(saved.delete(id)) }
            }
        }

    @Before
    fun showShell() {
        listOf(HOME, WORK).forEach { sessions.startSession(ProfileId(it), user = "dragon") }
        val shell =
            ShellViewModel(
                profiles = profiles,
                owners = ShellOwners(profiles, sessions, FakeAlertListSettings()),
                appearance = FakeAppearanceSettings(),
                data = data,
                assistant = ChosenAssistant(),
                silences = SilenceProblems(FakeProfileOwners(sessions)),
            )
        compose.setContent {
            val owner by shell.owner.collectAsStateWithLifecycle()
            val isDataLeft by shell.dataLeft.collectAsStateWithLifecycle()
            DragonEyeTheme(isMotionRemoved = true) {
                AppShell(
                    state = ShellState.Ready(listOf(SettingsKey)),
                    isMotionRemoved = true,
                    owner = owner,
                    screens = { navigator, _ ->
                        entry<SettingsKey> { Start(navigator) }
                        entry<ProfileKey> { key -> ProfileEnd(viewModel { modelOf(key.id) }) }
                    },
                ) { screens ->
                    Column {
                        if (isDataLeft) Text("data is left")
                        screens()
                    }
                }
            }
        }
    }

    @Test
    fun `a profile that is not the active one is gone, and the app says what is left`() {
        delete(WORK)

        compose.onNodeWithText("no profile").assertIsDisplayed()
        assertIsGone(WORK, next = HOME)
    }

    @Test
    fun `the active profile closes its screens, and the app says what is left at the first try`() {
        delete(HOME)

        compose.onNodeWithText("open $WORK").assertIsDisplayed()
        assertIsGone(HOME, next = WORK)
    }

    /** A full storage stops both writes. */
    @Test
    fun `the profile is also gone if the phone cannot write the sign-out`() {
        sessions.signOutError = StackError.StorageFailed

        delete(HOME)

        assertIsGone(HOME, next = WORK)
    }

    private fun delete(id: String) {
        compose.onNodeWithText("open $id").performClick()
        compose.onNodeWithText("delete").performClick()
        compose.waitForIdle()
    }

    private fun assertIsGone(
        id: String,
        next: String,
    ) {
        compose.onNodeWithText("data is left").assertIsDisplayed()
        runBlocking {
            assertEquals(listOf(next), profiles.profiles.first().map { it.name })
            assertEquals(next, profiles.active.first()?.name)
            assertEquals(SessionState.SignedOut, sessions.state(ProfileId(id)).first())
            store.isFailing = false
            data.repeat()
        }
        compose.onNodeWithText("data is left").assertDoesNotExist()
    }

    private fun modelOf(id: String) =
        ProfileViewModel(
            id = id,
            profiles = profiles,
            sessions = sessions,
            catalog = FakeDashboardCatalog(),
            storageKey = FakeStorageKey(),
        )
}

@Composable
private fun Start(navigator: Navigator) {
    Column {
        listOf(HOME, WORK).forEach { id ->
            Button(onClick = { navigator.open(ProfileKey(id)) }) { Text("open $id") }
        }
    }
}

@Composable
private fun ProfileEnd(model: ProfileViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    Column {
        Text((state as? ProfileState.Content)?.run { profile.name } ?: "no profile")
        Button(onClick = model::delete) { Text("delete") }
    }
}
