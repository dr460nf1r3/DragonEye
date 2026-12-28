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
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.settings.navigation.ProfileKey
import org.dr460nf1r3.dragoneye.feature.settings.navigation.SettingsKey
import org.dr460nf1r3.dragoneye.feature.settings.profile.ProfileState
import org.dr460nf1r3.dragoneye.feature.settings.profile.ProfileViewModel
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppearanceSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.startSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    private val profiles =
        FakeProfileStore(
            SAMPLE_PROFILE.copy(id = ProfileId(HOME), name = HOME),
            SAMPLE_PROFILE.copy(id = ProfileId(WORK), name = WORK),
        )
    private val sessions = FakeSessions()

    @Before
    fun showShell() {
        listOf(HOME, WORK).forEach { sessions.startSession(ProfileId(it), user = "dragon") }
        val shell = ShellViewModel(profiles, FakeAppearanceSettings(), sessions)
        compose.setContent {
            val owner by shell.owner.collectAsStateWithLifecycle()
            DragonEyeTheme(isMotionRemoved = true) {
                AppShell(
                    state = ShellState.Ready(listOf(SettingsKey)),
                    isMotionRemoved = true,
                    owner = owner,
                    screens = { navigator, _ ->
                        entry<SettingsKey> { Start(navigator) }
                        entry<ProfileKey> { key -> ProfileEnd(viewModel { modelOf(key.id) }) }
                    },
                ) { screens -> screens() }
            }
        }
        profiles.error = StackError.StorageFailed
    }

    @Test
    fun `a profile that is not the active one keeps its screen with the notice`() {
        delete(WORK)

        compose.onNodeWithText("$WORK: NOT_DELETED").assertIsDisplayed()
        assertIsSignedOutButThere(WORK)
    }

    /** A known gap. The record of a deletion that did not end will close it. */
    @Test
    fun `the active profile shows the start screen without a notice at the first try`() {
        delete(HOME)

        compose.onNodeWithText("open $HOME").assertIsDisplayed().performClick()
        compose.onNodeWithText("$HOME: no problem").assertIsDisplayed()
        assertIsSignedOutButThere(HOME)

        compose.onNodeWithText("delete").performClick()
        compose.onNodeWithText("$HOME: NOT_DELETED").assertIsDisplayed()
    }

    /** A full storage stops both writes. */
    @Test
    fun `the active profile keeps its screen with the notice if the sign-out fails too`() {
        sessions.isSignOutPossible = false

        delete(HOME)

        compose.onNodeWithText("$HOME: NOT_DELETED").assertIsDisplayed()
        assertTrue(runBlocking { sessions.state(ProfileId(HOME)).first() } is SessionState.SignedIn)
    }

    private fun delete(id: String) {
        compose.onNodeWithText("open $id").performClick()
        compose.onNodeWithText("delete").performClick()
        compose.waitForIdle()
    }

    private fun assertIsSignedOutButThere(id: String) =
        runBlocking {
            assertEquals(listOf(HOME, WORK), profiles.profiles.first().map { it.name })
            assertEquals(SessionState.SignedOut, sessions.state(ProfileId(id)).first())
        }

    private fun modelOf(id: String) =
        ProfileViewModel(id = id, profiles = profiles, sessions = sessions, catalog = FakeDashboardCatalog())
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
        (state as? ProfileState.Content)?.let { Text("${it.profile.name}: ${it.problem ?: "no problem"}") }
        Button(onClick = model::delete) { Text("delete") }
    }
}
